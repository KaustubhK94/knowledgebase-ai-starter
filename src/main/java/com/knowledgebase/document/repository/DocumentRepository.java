package com.knowledgebase.document.repository;

import com.knowledgebase.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByDeletedFalse();
    Document findByIdAndDeletedFalse(Long id);
}