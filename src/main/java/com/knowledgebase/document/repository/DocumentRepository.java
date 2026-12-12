package com.knowledgebase.document.repository;

import com.knowledgebase.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByDeletedFalse();
    Optional<Document> findByIdAndDeletedFalse(Long id);
}