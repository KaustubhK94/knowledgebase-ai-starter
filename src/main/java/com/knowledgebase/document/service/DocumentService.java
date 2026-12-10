package com.knowledgebase.document.service;

import com.knowledgebase.document.entity.Document;
import com.knowledgebase.document.repository.DocumentRepository;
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

    public DocumentService(DocumentRepository documentRepository, VectorStore vectorStore) {
        this.documentRepository = documentRepository;
        this.vectorStore = vectorStore;
    }

    public Document uploadAndProcessPdf(MultipartFile file, String category) {
        if (category == null || category.isBlank()) {
            category = "General";
        }

        String filename = file.getOriginalFilename();
        Document savedDoc = documentRepository.save(new Document(filename, category));

        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(file.getResource());
        List<org.springframework.ai.document.Document> pages = pdfReader.get();

        TokenTextSplitter splitter = new TokenTextSplitter();
        List<org.springframework.ai.document.Document> chunks = splitter.apply(pages);

        for (org.springframework.ai.document.Document chunk : chunks) {
            chunk.getMetadata().put("document_id", savedDoc.getId());
            chunk.getMetadata().put("filename", filename);
        }

        vectorStore.add(chunks);
        return savedDoc;
    }

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    // Returns the Document if found, or null if the ID does not exist
    public Document getDocumentById(Long id) {
        return documentRepository.findById(id).orElse(null);
    }

    // Returns true if deleted, or false if the ID does not exist
    public boolean deleteDocument(Long id) {
        if (!documentRepository.existsById(id)) {
            return false;
        }
        vectorStore.delete("document_id == " + id);
        documentRepository.deleteById(id);
        return true;
    }
}