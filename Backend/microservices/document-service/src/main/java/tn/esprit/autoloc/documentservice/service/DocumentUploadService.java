package tn.esprit.autoloc.documentservice.service;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.documentservice.client.ProjectClient;
import tn.esprit.autoloc.documentservice.dto.ProjectResponse;
import tn.esprit.autoloc.documentservice.model.Document;
import tn.esprit.autoloc.documentservice.model.DocumentVersion;
import tn.esprit.autoloc.documentservice.repository.DocumentRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentVersionRepository;

import java.nio.file.Path;
import java.util.UUID;

@Service
public class DocumentUploadService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final ProjectClient projectClient;
    private final DocumentFileStorage fileStorage;

    public DocumentUploadService(DocumentRepository documentRepository,
                                 DocumentVersionRepository versionRepository,
                                 ProjectClient projectClient,
                                 DocumentFileStorage fileStorage) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.projectClient = projectClient;
        this.fileStorage = fileStorage;
    }

    @Transactional
    public Document upload(Integer projectId, MultipartFile file, String description, UUID uploadedBy) {
        ProjectResponse project = requireActiveProject(projectId);
        DocumentFileStorage.StoredFile storedFile = fileStorage.store(file);
        try {
            String name = safeFileName(file.getOriginalFilename());
            Document document = new Document(null, name, description, storedFile.extension(), uploadedBy, "ACTIVE");
            document.setProjectServiceId(project.id());
            document.setOrganizationId(project.organizationId());
            document = documentRepository.save(document);

            DocumentVersion version = new DocumentVersion(1,
                    "/api/documents/" + document.getId() + "/file", storedFile.storageKey(), storedFile.size(),
                    storedFile.sha256(), uploadedBy, "PENDING", false);
            document.addVersion(version);
            version = versionRepository.save(version);
            document.setCurrentVersion(version);
            return documentRepository.save(document);
        } catch (RuntimeException exception) {
            fileStorage.delete(storedFile.storageKey());
            throw exception;
        }
    }

    public DownloadedFile download(UUID documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        DocumentVersion version = versionRepository
                .findFirstByDocument_IdOrderByVersionNumberDesc(documentId);
        if (version == null || version.getStorageKey() == null || version.getStorageKey().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No file is stored for this document");
        }
        return new DownloadedFile(document.getName(), fileStorage.load(version.getStorageKey()));
    }

    private ProjectResponse requireActiveProject(Integer projectId) {
        if (projectId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "projectId is required");
        }
        try {
            ProjectResponse project = projectClient.findById(projectId);
            if (project.status() == null || !"ACTIVE".equalsIgnoreCase(project.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Project must be active");
            }
            return project;
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to validate project status", e);
        }
    }

    private String safeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File name is required");
        }
        String normalized = originalFilename.replace('\\', '/');
        String name = Path.of(normalized).getFileName().toString();
        if (name.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File name must not exceed 255 characters");
        }
        return name;
    }

    public record DownloadedFile(String name, Resource resource) {
    }
}