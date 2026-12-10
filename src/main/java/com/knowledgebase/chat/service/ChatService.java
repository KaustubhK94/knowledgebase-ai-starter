package com.knowledgebase.chat.service;

import com.knowledgebase.chat.dto.ChatResponse;
import com.knowledgebase.chat.entity.Conversation;
import com.knowledgebase.chat.entity.Message;
import com.knowledgebase.chat.repository.ConversationRepository;
import com.knowledgebase.chat.repository.MessageRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    public ChatService(ChatClient.Builder builder,
                       VectorStore vectorStore,
                       ConversationRepository conversationRepository,
                       MessageRepository messageRepository) {
        this.chatClient = builder.build();
        this.vectorStore = vectorStore;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    public Conversation createConversation(String title) {
        if (title == null || title.isBlank()) {
            title = "New Chat";
        }
        return conversationRepository.save(new Conversation(title));
    }

    public List<Conversation> getAllConversations() {
        return conversationRepository.findAll();
    }

    // Returns null if conversationId does not exist, otherwise returns the message list
    public List<Message> getChatHistory(Long conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            return null;
        }
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    // Returns null if conversationId does not exist
    public ChatResponse askQuestion(Long conversationId, String question) {
        Conversation conversation = conversationRepository.findById(conversationId).orElse(null);
        if (conversation == null) {
            return null;
        }

        // 1. Load previous messages so Gemini has conversation memory
        List<Message> previousMessages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        String history = previousMessages.stream()
                .map(msg -> msg.getRole() + ": " + msg.getContent())
                .collect(Collectors.joining("\n"));

        // 2. Save the user's new question to PostgreSQL
        messageRepository.save(new Message(conversation, "USER", question));

        // 3. Search pgvector for the top 3 matching document chunks
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(3)
                .build();
        List<Document> similarChunks = vectorStore.similaritySearch(searchRequest);

        String context = similarChunks.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));

        List<String> sources = similarChunks.stream()
                .map(doc -> String.valueOf(doc.getMetadata().getOrDefault("filename", "Unknown")))
                .distinct()
                .toList();

        // 4. Send conversation history + document context + new question to Gemini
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

        // 5. Save Gemini's reply to PostgreSQL
        messageRepository.save(new Message(conversation, "ASSISTANT", answer));

        return new ChatResponse(conversationId, answer, sources);
    }

    // Returns true if deleted, or false if the conversationId does not exist
    @Transactional
    public boolean deleteConversation(Long conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            return false;
        }
        messageRepository.deleteByConversationId(conversationId);
        conversationRepository.deleteById(conversationId);
        return true;
    }
}