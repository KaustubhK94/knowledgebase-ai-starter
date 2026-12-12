package com.knowledgebase.chat.controller;

import com.knowledgebase.chat.dto.ChatRequest;
import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.entity.Conversation;
import com.knowledgebase.chat.entity.Message;
import com.knowledgebase.chat.service.ChatService;
import jakarta.validation.Valid;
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
        return ResponseEntity.ok(chatService.getAllConversations());
    }

    // 3. Ask a question inside a conversation: POST http://localhost:8080/api/chat/1
    @PostMapping("/{conversationId}")
    public ResponseEntity<ChatResponse> chat(@PathVariable Long conversationId,
                                             @Valid @RequestBody ChatRequest request) {
        ChatResponse response = chatService.askQuestion(conversationId, request.getQuestion());
        return ResponseEntity.ok(response);
    }

    // 4. View full chat history: GET http://localhost:8080/api/chat/history/1
    @GetMapping("/history/{conversationId}")
    public ResponseEntity<List<Message>> getHistory(@PathVariable Long conversationId) {
        return ResponseEntity.ok(chatService.getChatHistory(conversationId));
    }

    // 5. Delete a conversation: DELETE http://localhost:8080/api/chat/1
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long conversationId) {
        chatService.deleteConversation(conversationId);
        return ResponseEntity.noContent().build();
    }
}