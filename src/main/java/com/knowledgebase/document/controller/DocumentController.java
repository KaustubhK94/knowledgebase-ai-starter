package com.knowledgebase.document.controller;

import com.knowledgebase.document.entity.Document;
import com.knowledgebase.document.service.DocumentService;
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

    // POST http://localhost:8080/api/documents/upload
    @PostMapping("/upload")
    public Document uploadDocument(@RequestParam("file") MultipartFile file,
                                   @RequestParam(defaultValue = "General") String category) {
        return documentService.uploadAndProcessPdf(file, category);
    }

    // GET http://localhost:8080/api/documents
    @GetMapping
    public List<Document> getAllDocuments() {
        return documentService.getAllDocuments();
    }
}