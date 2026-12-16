package com.smarterp.documentai.controller;

import com.smarterp.documentai.dto.CompleteDocumentRequest;
import com.smarterp.documentai.dto.CreateDocumentRequest;
import com.smarterp.documentai.dto.DocumentResponse;
import com.smarterp.documentai.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    @GetMapping
    public List<DocumentResponse> listDocuments() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse registerDocument(@Valid @RequestBody CreateDocumentRequest request) {
        return service.register(request);
    }

    @PostMapping("/{id}/processing")
    public DocumentResponse startProcessing(@PathVariable Long id) {
        return service.startProcessing(id);
    }

    @PutMapping("/{id}/result")
    public DocumentResponse completeProcessing(
            @PathVariable Long id,
            @Valid @RequestBody CompleteDocumentRequest request) {
        return service.complete(id, request);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestParam("file") MultipartFile file) {
        return service.upload(file);
    }
}