package com.knowledgebase.document.service;

import com.knowledgebase.document.entity.Document;
import com.knowledgebase.document.repository.DocumentRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    // Defines the JSON structure Spring AI asks Gemini to return
    public record CategoryResult(String category) {}

    public DocumentService(DocumentRepository documentRepository,
                           VectorStore vectorStore,
                           ChatClient.Builder builder) {
        this.documentRepository = documentRepository;
        this.vectorStore = vectorStore;
        this.chatClient = builder.build();
    }

    public Document uploadAndProcessPdf(MultipartFile file, String category) {
        // 1. Extract text pages from the PDF first
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(file.getResource());
        List<org.springframework.ai.document.Document> pages = pdfReader.get();

        // 2. Auto-categorize with Gemini if no category was passed
        if (category == null || category.isBlank()) {
            category = detectCategory(pages);
        }

        // 3. Save document metadata in PostgreSQL
        String filename = file.getOriginalFilename();
        Document savedDoc = documentRepository.save(new Document(filename, category));

        // 4. Split text into chunks, attach metadata, and store vectors in pgvector
        TokenTextSplitter splitter = new TokenTextSplitter();
        List<org.springframework.ai.document.Document> chunks = splitter.apply(pages);

        for (org.springframework.ai.document.Document chunk : chunks) {
            chunk.getMetadata().put("document_id", savedDoc.getId());
            chunk.getMetadata().put("filename", filename);
        }

        vectorStore.add(chunks);
        return savedDoc;
    }

    private String detectCategory(List<org.springframework.ai.document.Document> pages) {
        if (pages == null || pages.isEmpty()) {
            return "General";
        }

        String firstPageText = pages.get(0).getText();
        if (firstPageText == null || firstPageText.isBlank()) {
            return "General";
        }

        // Send up to the first 1,500 characters so classification stays fast
        String excerpt = firstPageText.length() > 1500
                ? firstPageText.substring(0, 1500)
                : firstPageText;

        CategoryResult result = chatClient.prompt()
                .user("""
                        Classify the following document excerpt into exactly one of these four categories:
                        HR, Technical, Finance, or General.

                        Excerpt:
                        %s
                        """.formatted(excerpt))
                .call()
                .entity(CategoryResult.class);

        if (result == null || result.category() == null) {
            return "General";
        }

        String detected = result.category().trim();
        if (detected.equalsIgnoreCase("HR")) {
            return "HR";
        } else if (detected.equalsIgnoreCase("Technical")) {
            return "Technical";
        } else if (detected.equalsIgnoreCase("Finance")) {
            return "Finance";
        } else {
            return "General";
        }
    }

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    public Document getDocumentById(Long id) {
        return documentRepository.findById(id).orElse(null);
    }

    public boolean deleteDocument(Long id) {
        if (!documentRepository.existsById(id)) {
            return false;
        }
        vectorStore.delete("document_id == " + id);
        documentRepository.deleteById(id);
        return true;
    }
}