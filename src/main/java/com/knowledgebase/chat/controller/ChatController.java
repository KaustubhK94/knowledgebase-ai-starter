package com.knowledgebase.chat.controller;

import com.knowledgebase.chat.dto.ChatRequest;
import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.service.ChatService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // POST http://localhost:8080/api/chat
    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return chatService.askQuestion(request.getQuestion());
    }
}