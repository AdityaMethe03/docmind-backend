package com.example.docmind.modules.documentmetadata;

import com.example.docmind.common.document.DocumentIngestionService;
import com.example.docmind.common.document.DocumentParserService;
import com.example.docmind.modules.documentmetadata.dtos.DocumentResponseDto;
import com.example.docmind.modules.documentmetadata.enums.DocumentMetadataStatusEnum;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentMetadataService {

    private static final Logger log = LoggerFactory.getLogger(DocumentMetadataService.class);

    private final DocumentMetadataRepository documentMetadataRepository;
    private final DocumentParserService documentParserService;
    private final DocumentIngestionService documentIngestionService;
    private final JdbcTemplate jdbcTemplate;

    //method to upload and parse document
    public DocumentResponseDto uploadAndProcess(MultipartFile file) {

        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octat-stream";

        //create document metadata
        DocumentMetadata documentMetadata = DocumentMetadata.builder()
                .fileName(fileName)
                .contentType(contentType)
                .status(DocumentMetadataStatusEnum.UPLOADING)
                .fileSize(file.getSize())
                .createdAt(LocalDateTime.now())
                .build();

        //save document metadata
        documentMetadata = documentMetadataRepository.save(documentMetadata);

        //parse the file
        List<Document> parsedDocs = documentParserService.parse(file);

        //ingest service
        int chunksCreated = documentIngestionService.ingest(documentMetadata, parsedDocs);

//        documentMetadata.setTotalChunks(chunksCreated);

        return DocumentResponseDto.builder()
                .id(documentMetadata.getId())
                .fileName(documentMetadata.getFileName())
                .fileSize(documentMetadata.getFileSize())
                .chunksCreated(chunksCreated)
                .status(documentMetadata.getStatus())
                .message("Document successfully processed and indexed.")
                .build();
    }
}
