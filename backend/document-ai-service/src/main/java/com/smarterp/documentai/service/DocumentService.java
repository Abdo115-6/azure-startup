package com.smarterp.documentai.service;

import com.smarterp.documentai.dto.CompleteDocumentRequest;
import com.smarterp.documentai.dto.CreateDocumentRequest;
import com.smarterp.documentai.dto.DocumentResponse;
import com.smarterp.documentai.entity.DocumentRecord;
import com.smarterp.documentai.entity.DocumentStatus;
import com.smarterp.documentai.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import net.sourceforge.tess4j.Tesseract;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentService {

    private final DocumentRepository repository;

    @Value("${smarterp.document.upload-dir:uploads/documents}")
    private String uploadDirectory;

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

    public DocumentResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A document file is required");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Maximum file size is 10 MB");
        }

        String originalName = file.getOriginalFilename() == null ? "document" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        String extension = originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)
                : "bin";
        if (!List.of("pdf", "jpg", "jpeg", "png", "xlsx").contains(extension)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Supported formats: PDF, JPG, PNG and XLSX");
        }

        try {
            Path directory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            String storedName = java.util.UUID.randomUUID() + "-" + originalName.replaceAll("[^A-Za-z0-9._-]", "_");
            Path storedFile = directory.resolve(storedName);
            Files.copy(file.getInputStream(), storedFile, StandardCopyOption.REPLACE_EXISTING);

            DocumentRecord document = new DocumentRecord();
            document.setOriginalFileName(originalName);
            document.setContentType(contentType);
            document.setStorageReference(storedFile.toString());
            document.setStatus(DocumentStatus.PROCESSING);
            try {
                String extracted = extractText(storedFile, extension);
                document.setExtractedText(extracted);
                document.setStatus(DocumentStatus.PROCESSED);
            } catch (Exception extractionFailure) {
                document.setExtractedText("Extraction failed: " + extractionFailure.getMessage());
                document.setStatus(DocumentStatus.FAILED);
            }
            return toResponse(repository.save(document));
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Document could not be stored", exception);
        }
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

    private String extractText(Path file, String extension) throws Exception {
        if ("pdf".equals(extension)) {
            try (PDDocument document = Loader.loadPDF(file.toFile())) {
                String text = new PDFTextStripper().getText(document);
                if (text == null || text.isBlank()) {
                    throw new IllegalStateException("Scanned PDF requires OCR; no text layer was found");
                }
                return text;
            }
        }
        if ("xlsx".equals(extension)) {
            StringBuilder text = new StringBuilder();
            try (XSSFWorkbook workbook = new XSSFWorkbook(file.toFile())) {
                for (Sheet sheet : workbook) {
                    text.append("Sheet: ").append(sheet.getSheetName()).append('\n');
                    for (Row row : sheet) {
                        row.forEach(cell -> text.append(cell.toString()).append('\t'));
                        text.append('\n');
                    }
                }
            }
            return text.toString();
        }

        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IllegalStateException("Unsupported or corrupted image");
        }
        Tesseract tesseract = new Tesseract();
        tesseract.setLanguage("eng");
        tesseract.setDatapath(System.getenv().getOrDefault("TESSDATA_PREFIX", "C:/Program Files/Tesseract-OCR/tessdata"));
        return tesseract.doOCR(image);
    }
}