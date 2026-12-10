package com.knowledgebase.chat.controller;

import com.knowledgebase.chat.dto.ChatRequest;
import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.entity.Conversation;
import com.knowledgebase.chat.entity.Message;
import com.knowledgebase.chat.service.ChatService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // 1. Start a new conversation: POST http://localhost:8080/api/chat/conversations?title=Claims+JD
    @PostMapping("/conversations")
    public ResponseEntity<Conversation> createConversation(@RequestParam(defaultValue = "New Chat") String title) {
        Conversation created = chatService.createConversation(title);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // 2. List all conversations: GET http://localhost:8080/api/chat/conversations
    @GetMapping("/conversations")
    public ResponseEntity<List<Conversation>> getConversations() {
        List<Conversation> conversations = chatService.getAllConversations();
        return ResponseEntity.ok(conversations);
    }

    // 3. Ask a question inside a conversation: POST http://localhost:8080/api/chat/1
    @PostMapping("/{conversationId}")
    public ResponseEntity<ChatResponse> chat(@PathVariable Long conversationId, @RequestBody ChatRequest request) {
        if (request == null || request.getQuestion() == null || request.getQuestion().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        ChatResponse response = chatService.askQuestion(conversationId, request.getQuestion());
        if (response == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(response);
    }

    // 4. View full chat history: GET http://localhost:8080/api/chat/history/1
    @GetMapping("/history/{conversationId}")
    public ResponseEntity<List<Message>> getHistory(@PathVariable Long conversationId) {
        List<Message> history = chatService.getChatHistory(conversationId);
        if (history == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(history);
    }

    // 5. Delete a conversation: DELETE http://localhost:8080/api/chat/1
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long conversationId) {
        boolean deleted = chatService.deleteConversation(conversationId);
        if (!deleted) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}