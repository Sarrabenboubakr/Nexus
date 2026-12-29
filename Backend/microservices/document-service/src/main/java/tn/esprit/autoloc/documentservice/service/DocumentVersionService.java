package tn.esprit.autoloc.documentservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.documentservice.dto.DocumentVersionRequest;
import tn.esprit.autoloc.documentservice.model.Document;
import tn.esprit.autoloc.documentservice.model.DocumentVersion;
import tn.esprit.autoloc.documentservice.messaging.DocumentEventPublisher;
import tn.esprit.autoloc.documentservice.repository.DocumentRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentVersionRepository;

import java.util.List;
import java.util.UUID;

@Service
public class DocumentVersionService {

    private final DocumentVersionRepository documentVersionRepository;
    private final DocumentRepository documentRepository;
    private final DocumentEventPublisher eventPublisher;

    public DocumentVersionService(DocumentVersionRepository documentVersionRepository,
                                  DocumentRepository documentRepository,
                                  DocumentEventPublisher eventPublisher) {
        this.documentVersionRepository = documentVersionRepository;
        this.documentRepository = documentRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<DocumentVersion> findAll() {
        return documentVersionRepository.findAll();
    }

    public DocumentVersion findById(UUID id) {
        return documentVersionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Document version not found"));
    }

    @Transactional
    public DocumentVersion create(DocumentVersionRequest request) {
        Document document = findDocument(request.documentId());
        if ("ARCHIVED".equalsIgnoreCase(document.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot create a version for an archived document");
        }
        DocumentVersion previousVersion = documentVersionRepository
                .findFirstByDocument_IdOrderByVersionNumberDesc(document.getId());
        int previousVersionNumber = previousVersion == null ? 0 : previousVersion.getVersionNumber();
        if (request.versionNumber() != previousVersionNumber + 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Version number must be the next sequence number");
        }
        DocumentVersion version = new DocumentVersion(request.versionNumber(), request.fileUrl(),
                request.storageKey(), request.fileSize(), request.sha256Hash(), request.uploadedBy(),
                request.validationStatus(), Boolean.TRUE.equals(request.locked()));
        document.addVersion(version);
        DocumentVersion savedVersion = documentVersionRepository.save(version);
        document.setCurrentVersion(savedVersion);
        documentRepository.save(document);
        if (previousVersionNumber > 0 && document.getProjectServiceId() != null) {
            eventPublisher.publishDocumentVersionCreated(document, savedVersion);
        }
        return savedVersion;
    }

    public DocumentVersion update(UUID id, DocumentVersionRequest request) {
        DocumentVersion version = findById(id);
        if (!version.getDocumentId().equals(request.documentId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "documentId cannot be changed");
        }
        version.update(request.versionNumber(), request.fileUrl(), request.storageKey(), request.fileSize(),
                request.sha256Hash(), request.uploadedBy(), request.validationStatus(),
                Boolean.TRUE.equals(request.locked()));
        return documentVersionRepository.save(version);
    }

    @Transactional
    public void delete(UUID id) {
        DocumentVersion version = findById(id);
        Document document = findDocument(version.getDocumentId());
        if (id.equals(document.getCurrentVersionId())) {
            document.setCurrentVersion(null);
            documentRepository.saveAndFlush(document);
        }
        documentVersionRepository.delete(version);
    }

    private Document findDocument(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
    }
}