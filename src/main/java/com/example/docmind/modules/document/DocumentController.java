package com.example.docmind.modules.document;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController()
@RequestMapping("/api/v1/documents")
@Tag(name="V1 Document")
public class DocumentController {

    @PostMapping
    @Operation(summary = "Upload and index a document(PDF, DOCX, TEXT, MD, CSV)")
    public ResponseEntity<String> uploadDocument() {
        return ResponseEntity.ok("Uploaded");
    }
}
