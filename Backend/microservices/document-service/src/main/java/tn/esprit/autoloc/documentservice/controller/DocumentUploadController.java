package tn.esprit.autoloc.documentservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaTypeFactory;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.autoloc.documentservice.model.Document;
import tn.esprit.autoloc.documentservice.service.DocumentUploadService;

import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentUploadController {

    private final DocumentUploadService uploadService;

    public DocumentUploadController(DocumentUploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Téléverser un document pour un projet actif")
    public ResponseEntity<Document> upload(@RequestParam("projectId") Integer projectId,
                                           @RequestParam("file") MultipartFile file,
                                           @RequestParam(value = "description", required = false) String description,
                                           @RequestParam(value = "uploadedBy", required = false) UUID uploadedBy) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(uploadService.upload(projectId, file, description, uploadedBy));
    }

    @GetMapping("/{documentId}/file")
    public ResponseEntity<Resource> download(@PathVariable UUID documentId) {
        DocumentUploadService.DownloadedFile file = uploadService.download(documentId);
        MediaType mediaType = MediaTypeFactory.getMediaType(file.name()).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Content-Disposition", ContentDisposition.attachment().filename(file.name()).build().toString())
                .body(file.resource());
    }
}