package com.knowledgebase.document.controller;

import com.knowledgebase.document.entity.Document;
import com.knowledgebase.document.service.DocumentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    // 1. Upload a PDF: POST http://localhost:8080/api/documents/upload
    @PostMapping("/upload")
    public ResponseEntity<Document> uploadDocument(@RequestParam("file") MultipartFile file,
                                                   @RequestParam(required = false) String category) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            return ResponseEntity.badRequest().build();
        }

        Document savedDoc = documentService.uploadAndProcessPdf(file, category);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedDoc);
    }

    // 2. Get all documents: GET http://localhost:8080/api/documents
    @GetMapping
    public ResponseEntity<List<Document>> getAllDocuments() {
        List<Document> documents = documentService.getAllDocuments();
        return ResponseEntity.ok(documents);
    }

    // 3. Get a single document by ID: GET http://localhost:8080/api/documents/1
    @GetMapping("/{id}")
    public ResponseEntity<Document> getDocumentById(@PathVariable Long id) {
        Document doc = documentService.getDocumentById(id);
        if (doc == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(doc);
    }

    // 4. Delete a document by ID: DELETE http://localhost:8080/api/documents/1
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long id) {
        boolean deleted = documentService.deleteDocument(id);
        if (!deleted) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    // 5. Restore a soft-deleted document: POST http://localhost:8080/api/documents/4/restore
    @PostMapping("/{id}/restore")
    public ResponseEntity<Document> restoreDocument(@PathVariable Long id) {
        Document restored = documentService.restoreDocument(id);
        if (restored == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(restored);
    }

}