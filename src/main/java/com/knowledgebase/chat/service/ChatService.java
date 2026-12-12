package com.knowledgebase.chat.service;

import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.entity.Conversation;
import com.knowledgebase.chat.entity.Message;
import com.knowledgebase.chat.repository.ConversationRepository;
import com.knowledgebase.chat.repository.MessageRepository;
import com.knowledgebase.document.repository.DocumentRepository;
import com.knowledgebase.exception.ResourceNotFoundException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final DocumentRepository documentRepository;

    public ChatService(ChatClient.Builder builder,
                       VectorStore vectorStore,
                       ConversationRepository conversationRepository,
                       MessageRepository messageRepository,
                       DocumentRepository documentRepository) {
        this.chatClient = builder.build();
        this.vectorStore = vectorStore;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.documentRepository = documentRepository;
    }

    public Conversation createConversation(String title) {
        // Business rule: fallback to default title if blank
        if (title == null || title.isBlank()) {
            title = "New Chat";
        }
        return conversationRepository.save(new Conversation(title.trim()));
    }

    public List<Conversation> getAllConversations() {
        return conversationRepository.findAll();
    }

    public List<Message> getChatHistory(Long conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new ResourceNotFoundException("Conversation not found with id: " + conversationId);
        }
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    public ChatResponse askQuestion(Long conversationId, String question) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with id: " + conversationId));

        // 1. Load previous messages so Gemini has conversation memory
        List<Message> previousMessages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        String history = previousMessages.stream()
                .map(msg -> msg.getRole() + ": " + msg.getContent())
                .collect(Collectors.joining("\n"));

        // 2. Save the user's new question to PostgreSQL
        messageRepository.save(new Message(conversation, "USER", question));

        // 3. Collect IDs of active (non-deleted) documents
        List<com.knowledgebase.document.entity.Document> activeDocs = documentRepository.findByDeletedFalse();
        Set<Long> activeDocIds = new HashSet<>();
        for (com.knowledgebase.document.entity.Document doc : activeDocs) {
            activeDocIds.add(doc.getId());
        }

        // 4. Search pgvector and keep only the top 3 chunks from active documents
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(10)
                .build();
        List<Document> candidateChunks = vectorStore.similaritySearch(searchRequest);

        List<Document> similarChunks = new ArrayList<>();
        for (Document chunk : candidateChunks) {
            Object docIdObj = chunk.getMetadata().get("document_id");
            if (docIdObj != null) {
                Long docId = Long.valueOf(docIdObj.toString());
                if (activeDocIds.contains(docId)) {
                    similarChunks.add(chunk);
                    if (similarChunks.size() == 3) {
                        break;
                    }
                }
            }
        }

        String context = similarChunks.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));

        List<String> sources = similarChunks.stream()
                .map(doc -> String.valueOf(doc.getMetadata().getOrDefault("filename", "Unknown")))
                .distinct()
                .toList();

        // 5. Send conversation history + document context + new question to Gemini
        String prompt = """
                Answer the question using only the document context below.
                Use the conversation history to understand follow-up questions.
                If the answer is not in the document context, say "I could not find that in the uploaded documents."

                Conversation History:
                %s

                Document Context:
                %s

                Question: %s
                """.formatted(history, context, question);

        String answer = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        // 6. Save Gemini's reply to PostgreSQL
        messageRepository.save(new Message(conversation, "ASSISTANT", answer));

        return new ChatResponse(conversationId, answer, sources);
    }

    @Transactional
    public void deleteConversation(Long conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new ResourceNotFoundException("Conversation not found with id: " + conversationId);
        }
        messageRepository.deleteByConversationId(conversationId);
        conversationRepository.deleteById(conversationId);
    }
}