package com.example.docmind.common.document;

import com.example.docmind.common.exceptions.DocumentProcessingException;
import com.example.docmind.config.AppProperties;
import com.example.docmind.modules.documentmetadata.DocumentMetadata;
import com.example.docmind.modules.documentmetadata.DocumentMetadataRepository;
import com.example.docmind.modules.documentmetadata.enums.DocumentMetadataStatusEnum;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DocumentIngestionService {

    private final static Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final VectorStore vectorStore;
    private final DocumentMetadataRepository documentMetadataRepository;
    private final AppProperties appProperties;

    public int ingest(DocumentMetadata metadata, List<Document> parsedDocs) {
        log.info("Ingesting document [id={}, name={}, pages={}]", metadata.getId(), metadata.getFileName(), metadata.getFileSize());

        try {
            metadata.setStatus(DocumentMetadataStatusEnum.PROCESSING);
            metadata.setTotalPages(parsedDocs.size());

            //1. Text chunking using TokenTextSplitter
            TokenTextSplitter tokenTextSplitter = TokenTextSplitter.builder()
                    .withChunkSize(appProperties.getRag().getChunkSize())
                    .withMinChunkSizeChars(appProperties.getRag().getMinChunkSizeChars())
                    .withMinChunkLengthToEmbed(appProperties.getRag().getMinChunkLengthToEmbed())
                    .withMaxNumChunks(appProperties.getRag().getMaxNumChunks())
                    .withChunkOverlap(appProperties.getRag().getChunkOverlap())
                    .withKeepSeparator(true)
                    .build();

            List<Document> chunks = tokenTextSplitter.apply(parsedDocs);
            if(chunks.isEmpty()) {
                metadata.setStatus(DocumentMetadataStatusEnum.FAILED);
                metadata.setErrorMessage("Document appears to be empty or unscannable");
                documentMetadataRepository.save(metadata);
                return 0;
            }

            //2. Metadata enrichment on each chunk
            List<Document> enrichedChunks = new ArrayList<>();
            for(int i=0; i<chunks.size(); i++) {
                Document chunk = chunks.get(i);
                Map<String, Object> enrichedMetadata = new HashMap<>(chunk.getMetadata());
                enrichedMetadata.put("documentId", metadata.getId().toString());
                enrichedMetadata.put("fileName", metadata.getFileName());
                enrichedMetadata.put("contentType", metadata.getContentType());
                enrichedMetadata.put("chunkIndex", i);
                //Preserve or calculate page number if available
                Object pageNumber = chunk.getMetadata().get("page_number");
                if(pageNumber == null) {
                    pageNumber = chunk.getMetadata().get("page_number");
                } else {
                    enrichedMetadata.put("page_number", pageNumber);
                }

                Document enrichedDoc = new Document(chunk.getText(), enrichedMetadata);
                enrichedChunks.add(enrichedDoc);
            }

            //3. write chunks and embeddings to pg vector
            log.info("Writing {} vector chunks to PgVectorStore for document: {}", enrichedChunks.size(), metadata.getFileName());
            vectorStore.add(enrichedChunks);

            //4. Update document status to index
            metadata.setStatus(DocumentMetadataStatusEnum.INDEXED);
            metadata.setTotalChunks(enrichedChunks.size());
            metadata.setErrorMessage(null);
            documentMetadataRepository.save(metadata);
            log.info("Successfully indexed document [id={}, name={}, chunks={}]", metadata.getId(), metadata.getFileName(), enrichedChunks.size());

            return enrichedChunks.size();
        } catch (Exception ex) {
            log.error("Failed to ingest document into vector store: {}", metadata.getFileName(), ex);
            metadata.setStatus(DocumentMetadataStatusEnum.FAILED);
            metadata.setErrorMessage(ex.getMessage());
            documentMetadataRepository.save(metadata);
            throw new DocumentProcessingException("Failed to index document: " + ex.getMessage(), ex);
        }
    }
}
