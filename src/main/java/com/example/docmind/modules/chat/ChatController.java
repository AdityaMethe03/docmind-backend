package com.example.docmind.modules.chat;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController()
@RequestMapping("/api/v1/chat")
@Tag(name="V1 Chat")
public class ChatController {

    @PostMapping
    public ResponseEntity<String> chat() {
        return ResponseEntity.ok("This is just testing configurations");
    }
}
