package com.knowledgebase.chat.service;

import com.knowledgebase.chat.dto.ChatResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public ChatService(ChatClient.Builder builder, VectorStore vectorStore) {
        this.chatClient = builder.build();
        this.vectorStore = vectorStore;
    }

    public ChatResponse askQuestion(String question) {
        // 1. Find the 3 most relevant chunks in pgvector
        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(3)
                .build();
        List<Document> similarChunks = vectorStore.similaritySearch(searchRequest);

        // 2. Join the matching chunk texts into one context block
        String context = similarChunks.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));

        // 3. Collect unique PDF filenames from chunk metadata for source citations
        List<String> sources = similarChunks.stream()
                .map(doc -> String.valueOf(doc.getMetadata().getOrDefault("filename", "Unknown")))
                .distinct()
                .toList();

        // 4. Ask Gemini using only the retrieved document context
        String prompt = """
                Answer the question using only the context below.
                If the answer is not in the context, say "I could not find that in the uploaded documents."

                Context:
                %s

                Question: %s
                """.formatted(context, question);

        String answer = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        return new ChatResponse(answer, sources);
    }
}