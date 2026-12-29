package tn.esprit.autoloc.documentservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.documentservice.dto.DocumentReviewSubmitRequest;
import tn.esprit.autoloc.documentservice.dto.DocumentTaskLinkRequest;
import tn.esprit.autoloc.documentservice.dto.ReviewDecisionRequest;
import tn.esprit.autoloc.documentservice.model.DocumentReview;
import tn.esprit.autoloc.documentservice.model.DocumentTaskLink;
import tn.esprit.autoloc.documentservice.service.DocumentWorkflowService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class DocumentWorkflowController {

    private final DocumentWorkflowService workflowService;

    public DocumentWorkflowController(DocumentWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/documents/{documentId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentTaskLink linkTask(@PathVariable UUID documentId,
                                     @Valid @RequestBody DocumentTaskLinkRequest request) {
        return workflowService.linkTask(documentId, request);
    }

    @PostMapping("/documents/{documentId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentReview submitReview(@PathVariable UUID documentId,
                                       @Valid @RequestBody DocumentReviewSubmitRequest request) {
        return workflowService.submitReview(documentId, request);
    }

    @GetMapping("/document-reviews/{reviewId}")
    public DocumentReview findReview(@PathVariable UUID reviewId) {
        return workflowService.findReview(reviewId);
    }

    @PutMapping("/document-reviews/{reviewId}/decision")
    public DocumentReview decideReview(@PathVariable UUID reviewId,
                                       @Valid @RequestBody ReviewDecisionRequest request) {
        return workflowService.decideReview(reviewId, request);
    }

    @GetMapping("/tasks/{taskId}/reviews")
    public List<DocumentReview> findReviewsForTask(@PathVariable Long taskId) {
        return workflowService.findReviewsForTask(taskId);
    }
}