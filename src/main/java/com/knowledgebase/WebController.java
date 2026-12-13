package com.knowledgebase;

import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.entity.Conversation;
import com.knowledgebase.chat.entity.Message;
import com.knowledgebase.chat.service.ChatService;
import com.knowledgebase.document.service.DocumentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class WebController {

    private final DocumentService documentService;
    private final ChatService chatService;

    public WebController(DocumentService documentService, ChatService chatService) {
        this.documentService = documentService;
        this.chatService = chatService;
    }

    // Loads the main page: http://localhost:8080/
    @GetMapping("/")
    public String home(@RequestParam(required = false) Long conversationId, Model model) {
        List<Conversation> conversations = chatService.getAllConversations();

        Conversation activeConversation = null;
        List<Message> messages = List.of();

        if (conversationId != null) {
            activeConversation = conversations.stream()
                    .filter(c -> c.getId().equals(conversationId))
                    .findFirst()
                    .orElse(null);
            if (activeConversation != null) {
                messages = chatService.getChatHistory(conversationId);
            }
        }

        model.addAttribute("documents", documentService.getAllDocuments());
        model.addAttribute("conversations", conversations);
        model.addAttribute("activeConversation", activeConversation);
        model.addAttribute("messages", messages);

        return "index"; // Renders src/main/resources/templates/index.html
    }

    // Handles the PDF upload form (Gemini detects the category automatically)
    @PostMapping("/upload")
    public String uploadPdf(@RequestParam("file") MultipartFile file,
                            @RequestParam(required = false) String category) {
        documentService.uploadAndProcessPdf(file, category);
        return "redirect:/";
    }

    // Handles the Delete (×) button next to each document
    @PostMapping("/documents/{id}/delete")
    public String deleteDocument(@PathVariable Long id) {
        documentService.deleteDocument(id);
        return "redirect:/";
    }

    // Handles the "+ New Chat" form
    @PostMapping("/conversations")
    public String createConversation(@RequestParam(defaultValue = "New Chat") String title) {
        Conversation created = chatService.createConversation(title);
        return "redirect:/?conversationId=" + created.getId();
    }

    // Handles sending a question in the chat bar
    @PostMapping("/chat")
    public String sendMessage(@RequestParam(required = false) Long conversationId,
                              @RequestParam String question,
                              RedirectAttributes redirectAttributes) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("Question cannot be empty");
        }

        if (conversationId == null) {
            String autoTitle = question.length() > 30 ? question.substring(0, 30) + "..." : question;
            conversationId = chatService.createConversation(autoTitle).getId();
        }

        ChatResponse response = chatService.askQuestion(conversationId, question);
        redirectAttributes.addFlashAttribute("lastSources", response.getSources());

        return "redirect:/?conversationId=" + conversationId;
    }

    // Handles the Delete (×) button next to each conversation
    @PostMapping("/conversations/{id}/delete")
    public String deleteConversation(@PathVariable Long id) {
        chatService.deleteConversation(id);
        return "redirect:/";
    }
}