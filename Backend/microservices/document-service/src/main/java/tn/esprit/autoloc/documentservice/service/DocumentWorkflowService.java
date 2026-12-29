package tn.esprit.autoloc.documentservice.service;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.documentservice.client.TaskClient;
import tn.esprit.autoloc.documentservice.dto.DocumentReviewSubmitRequest;
import tn.esprit.autoloc.documentservice.dto.DocumentTaskLinkRequest;
import tn.esprit.autoloc.documentservice.dto.ReviewDecisionRequest;
import tn.esprit.autoloc.documentservice.dto.TaskResponse;
import tn.esprit.autoloc.documentservice.dto.TaskWorkflowStatusRequest;
import tn.esprit.autoloc.documentservice.messaging.DocumentEventPublisher;
import tn.esprit.autoloc.documentservice.model.Document;
import tn.esprit.autoloc.documentservice.model.DocumentReview;
import tn.esprit.autoloc.documentservice.model.DocumentTaskLink;
import tn.esprit.autoloc.documentservice.model.DocumentVersion;
import tn.esprit.autoloc.documentservice.repository.DocumentPermissionRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentReviewRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentTaskLinkRepository;
import tn.esprit.autoloc.documentservice.repository.DocumentVersionRepository;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentWorkflowService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final DocumentTaskLinkRepository taskLinkRepository;
    private final DocumentReviewRepository reviewRepository;
    private final DocumentPermissionRepository permissionRepository;
    private final TaskClient taskClient;
    private final DocumentEventPublisher eventPublisher;

    public DocumentWorkflowService(DocumentRepository documentRepository,
                                   DocumentVersionRepository versionRepository,
                                   DocumentTaskLinkRepository taskLinkRepository,
                                   DocumentReviewRepository reviewRepository,
                                   DocumentPermissionRepository permissionRepository,
                                   TaskClient taskClient,
                                   DocumentEventPublisher eventPublisher) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.taskLinkRepository = taskLinkRepository;
        this.reviewRepository = reviewRepository;
        this.permissionRepository = permissionRepository;
        this.taskClient = taskClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public DocumentTaskLink linkTask(UUID documentId, DocumentTaskLinkRequest request) {
        Document document = findDocument(documentId);
        ensureDocumentIsActive(document);
        TaskResponse task = findTask(request.taskId());
        ensureTaskBelongsToProject(document, task);
        if ("DONE".equalsIgnoreCase(task.status()) || "BLOCKED".equalsIgnoreCase(task.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A completed or blocked task cannot be linked");
        }
        if (taskLinkRepository.existsByDocument_IdAndTaskId(documentId, request.taskId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document is already linked to this task");
        }
        return taskLinkRepository.save(new DocumentTaskLink(document, request.taskId()));
    }

    @Transactional
    public DocumentReview submitReview(UUID documentId, DocumentReviewSubmitRequest request) {
        Document document = findDocument(documentId);
        ensureDocumentIsActive(document);
        if (!taskLinkRepository.existsByDocument_IdAndTaskId(documentId, request.taskId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document must be linked to the task first");
        }
        TaskResponse task = findTask(request.taskId());
        ensureTaskBelongsToProject(document, task);
        if (!"IN_PROGRESS".equalsIgnoreCase(task.status()) && !"TO_FIX".equalsIgnoreCase(task.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Task must be IN_PROGRESS or TO_FIX");
        }
        DocumentVersion currentVersion = currentVersion(document);
        if ("APPROVED".equalsIgnoreCase(currentVersion.getValidationStatus())
                || "REJECTED".equalsIgnoreCase(currentVersion.getValidationStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Create a new document version before submitting another review");
        }
        updateTaskStatus(request.taskId(), "IN_REVIEW");
        return reviewRepository.save(new DocumentReview(document, request.taskId(),
                currentVersion.getVersionNumber(), request.submittedBy()));
    }

    @Transactional(noRollbackFor = StaleDocumentReviewException.class)
    public DocumentReview decideReview(UUID reviewId, ReviewDecisionRequest request) {
        DocumentReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        if (!"PENDING".equalsIgnoreCase(review.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Review is no longer pending");
        }
        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "decision must be APPROVED or REJECTED");
        }
        if ("REJECTED".equals(decision) && (request.comment() == null || request.comment().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection comment is required");
        }

        Document document = findDocument(review.getDocumentId());
        ensureDocumentIsActive(document);
        DocumentVersion reviewedVersion = versionRepository
                .findFirstByDocument_IdAndVersionNumber(document.getId(), review.getVersionNumber());
        if (reviewedVersion == null || !reviewedVersion.getId().equals(document.getCurrentVersionId())) {
            review.markOutdated();
            reviewRepository.save(review);
            throw new StaleDocumentReviewException();
        }

        String taskStatus = "APPROVED".equals(decision) ? "DONE" : "TO_FIX";
        updateTaskStatus(review.getTaskId(), taskStatus);
        review.decide(decision, request.comment(), request.reviewedBy());
        reviewedVersion.setValidationStatus(decision);
        document.setStatus("APPROVED".equals(decision) ? "APPROVED" : "ACTIVE");
        versionRepository.save(reviewedVersion);
        documentRepository.save(document);
        DocumentReview savedReview = reviewRepository.save(review);

        int totalDocuments = 0;
        int validatedDocuments = 0;
        if (document.getProjectServiceId() != null) {
            List<Document> projectDocuments = documentRepository.findByProjectServiceId(document.getProjectServiceId());
            totalDocuments = (int) projectDocuments.stream()
                    .filter(item -> !"ARCHIVED".equalsIgnoreCase(item.getStatus())).count();
            validatedDocuments = (int) projectDocuments.stream()
                    .filter(item -> "APPROVED".equalsIgnoreCase(item.getStatus())).count();
        }
        eventPublisher.publishReviewDecided(document, review.getTaskId(), savedReview.getId(), decision,
                request.comment(), request.reviewedBy(), validatedDocuments, totalDocuments);
        return savedReview;
    }

    public DocumentReview findReview(UUID reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
    }

    public List<DocumentReview> findReviewsForTask(Long taskId) {
        return reviewRepository.findByTaskIdOrderBySubmittedAtDesc(taskId);
    }

    @Transactional
    public void onDocumentVersionCreated(DocumentWorkflowEvent event) {
        UUID documentId = UUID.fromString(event.documentId());
        Document document = findDocument(documentId);
        List<DocumentReview> pendingReviews = reviewRepository.findByDocument_IdAndStatusIn(
                documentId, List.of("PENDING"));
        for (DocumentReview review : pendingReviews) {
            if (event.versionNumber() != null && review.getVersionNumber() < event.versionNumber()) {
                review.markOutdated();
                TaskResponse task = findTask(review.getTaskId());
                if ("IN_REVIEW".equalsIgnoreCase(task.status())) {
                    updateTaskStatus(review.getTaskId(), "IN_PROGRESS");
                }
                reviewRepository.save(review);
            }
        }
    }

    @Transactional
    public void archiveProject(Integer projectId) {
        archiveDocuments(documentRepository.findByProjectServiceId(projectId));
    }

    @Transactional
    public void archiveOrganization(UUID organizationId) {
        archiveDocuments(documentRepository.findByOrganizationId(organizationId));
    }

    private void archiveDocuments(List<Document> documents) {
        List<UUID> documentIds = documents.stream().map(Document::getId).toList();
        for (Document document : documents) {
            document.setStatus("ARCHIVED");
            List<DocumentReview> pendingReviews = reviewRepository.findByDocument_IdAndStatusIn(
                    document.getId(), List.of("PENDING"));
            pendingReviews.forEach(DocumentReview::cancel);
            reviewRepository.saveAll(pendingReviews);
        }
        documentRepository.saveAll(documents);
        if (!documentIds.isEmpty()) {
            permissionRepository.deleteByDocument_IdIn(documentIds);
        }
    }

    private Document findDocument(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    private void ensureDocumentIsActive(Document document) {
        if ("ARCHIVED".equalsIgnoreCase(document.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document is archived");
        }
    }

    private DocumentVersion currentVersion(Document document) {
        DocumentVersion version = versionRepository.findFirstByDocument_IdOrderByVersionNumberDesc(document.getId());
        if (version == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document has no version to review");
        }
        return version;
    }

    private TaskResponse findTask(Long taskId) {
        try {
            return taskClient.findById(taskId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to validate task", e);
        }
    }

    private void ensureTaskBelongsToProject(Document document, TaskResponse task) {
        if (document.getProjectServiceId() == null
                || !Long.valueOf(document.getProjectServiceId()).equals(task.projectId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Document and task must belong to the same project");
        }
    }

    private void updateTaskStatus(Long taskId, String status) {
        try {
            taskClient.updateWorkflowStatus(taskId, new TaskWorkflowStatusRequest(status));
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found");
        } catch (FeignException.Conflict e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Task workflow transition was rejected", e);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to update task workflow", e);
        }
    }

    private static class StaleDocumentReviewException extends ResponseStatusException {
        private StaleDocumentReviewException() {
            super(HttpStatus.CONFLICT, "Review targets an outdated document version");
        }
    }
}