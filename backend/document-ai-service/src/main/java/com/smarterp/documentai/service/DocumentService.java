package com.smarterp.documentai.service;

import com.smarterp.documentai.dto.CompleteDocumentRequest;
import com.smarterp.documentai.dto.CreateDocumentRequest;
import com.smarterp.documentai.dto.DocumentResponse;
import com.smarterp.documentai.entity.DocumentRecord;
import com.smarterp.documentai.entity.DocumentStatus;
import com.smarterp.documentai.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentService {

    private final DocumentRepository repository;

    public DocumentResponse register(CreateDocumentRequest request) {
        DocumentRecord document = new DocumentRecord();
        document.setOriginalFileName(request.originalFileName().trim());
        document.setContentType(request.contentType().trim());
        document.setStorageReference(request.storageReference().trim());
        document.setStatus(DocumentStatus.RECEIVED);
        return toResponse(repository.save(document));
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list() {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    public DocumentResponse startProcessing(Long id) {
        DocumentRecord document = find(id);
        requireStatus(document, DocumentStatus.RECEIVED);
        document.setStatus(DocumentStatus.PROCESSING);
        return toResponse(repository.save(document));
    }

    public DocumentResponse complete(Long id, CompleteDocumentRequest request) {
        DocumentRecord document = find(id);
        requireStatus(document, DocumentStatus.PROCESSING);
        document.setExtractedText(request.extractedText());
        document.setStatus(DocumentStatus.PROCESSED);
        return toResponse(repository.save(document));
    }

    private DocumentRecord find(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Document " + id + " was not found"));
    }

    private void requireStatus(DocumentRecord document, DocumentStatus expected) {
        if (document.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Document must be " + expected + " before this operation");
        }
    }

    private DocumentResponse toResponse(DocumentRecord document) {
        return new DocumentResponse(document.getId(), document.getOriginalFileName(), document.getContentType(),
                document.getStorageReference(), document.getStatus(), document.getExtractedText(), document.getCreatedAt());
    }
}