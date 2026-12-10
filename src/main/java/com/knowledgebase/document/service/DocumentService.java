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
        // 1. Save the document metadata in the 'documents' table
        String filename = file.getOriginalFilename();
        Document savedDoc = documentRepository.save(new Document(filename, category));

        // 2. Extract text page-by-page from the uploaded PDF
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(file.getResource());
        List<org.springframework.ai.document.Document> pages = pdfReader.get();

        // 3. Split the extracted text into smaller chunks for accurate search
        TokenTextSplitter splitter = new TokenTextSplitter();
        List<org.springframework.ai.document.Document> chunks = splitter.apply(pages);

        // 4. Tag every chunk with the database document ID and filename
        for (org.springframework.ai.document.Document chunk : chunks) {
            chunk.getMetadata().put("document_id", savedDoc.getId());
            chunk.getMetadata().put("filename", filename);
        }

        // 5. Convert chunks into vector embeddings and save them in pgvector
        vectorStore.add(chunks);

        return savedDoc;
    }

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }
}