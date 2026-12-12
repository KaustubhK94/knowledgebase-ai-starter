package com.knowledgebase.document.service;

import com.knowledgebase.document.entity.Document;
import com.knowledgebase.document.repository.DocumentRepository;
import com.knowledgebase.exception.ResourceNotFoundException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public record CategoryResult(String category) {}

    public DocumentService(DocumentRepository documentRepository,
                           VectorStore vectorStore,
                           ChatClient.Builder builder) {
        this.documentRepository = documentRepository;
        this.vectorStore = vectorStore;
        this.chatClient = builder.build();
    }

    public Document uploadAndProcessPdf(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are supported");
        }

        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(file.getResource());
        List<org.springframework.ai.document.Document> pages = pdfReader.get();

        if (pages == null || pages.isEmpty()) {
            throw new IllegalArgumentException("The uploaded PDF contains no readable pages");
        }

        if (category == null || category.isBlank()) {
            category = detectCategory(pages);
        }

        Document savedDoc = documentRepository.save(new Document(filename, category.trim()));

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
        String firstPageText = pages.get(0).getText();
        if (firstPageText == null || firstPageText.isBlank()) {
            return "General";
        }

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

    // Returns only active (non-deleted) documents
    public List<Document> getAllDocuments() {
        return documentRepository.findByDeletedFalse();
    }

    // Throws 404 if the ID does not exist or has been soft-deleted
    public Document getDocumentById(Long id) {
        return documentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));
    }

    // Soft-deletes the document by marking deleted = true
    public void deleteDocument(Long id) {
        Document doc = documentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));

        doc.setDeleted(true);
        doc.setDeletedAt(LocalDateTime.now());
        documentRepository.save(doc);
    }

    // Restores a soft-deleted document back to active status
    public Document restoreDocument(Long id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));

        if (!doc.isDeleted()) {
            throw new IllegalArgumentException("Document with id " + id + " is already active");
        }

        doc.setDeleted(false);
        doc.setDeletedAt(null);
        return documentRepository.save(doc);
    }
}