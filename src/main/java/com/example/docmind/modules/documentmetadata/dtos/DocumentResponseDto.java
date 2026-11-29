package com.example.docmind.modules.documentmetadata.dtos;

import com.example.docmind.modules.documentmetadata.enums.DocumentMetadataStatusEnum;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DocumentResponseDto {

    private UUID id;
    private String fileName;
    private Long fileSize;
    private DocumentMetadataStatusEnum status;
    private Integer chunksCreated;
    private String message;
}
