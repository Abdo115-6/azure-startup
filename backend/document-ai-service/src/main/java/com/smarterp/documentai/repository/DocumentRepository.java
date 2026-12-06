package com.smarterp.documentai.repository;

import com.smarterp.documentai.entity.DocumentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<DocumentRecord, Long> {
    List<DocumentRecord> findAllByOrderByCreatedAtDesc();
}