package tn.esprit.autoloc.documentservice.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "document_reviews")
public class DocumentReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_document_review_document"))
    @JsonIgnore
    private Document document;

    @Column(name = "document_id", insertable = false, updatable = false)
    private UUID documentId;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "submitted_by")
    private UUID submittedBy;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    protected DocumentReview() {
    }

    public DocumentReview(Document document, Long taskId, Integer versionNumber, UUID submittedBy) {
        this.document = document;
        this.documentId = document.getId();
        this.taskId = taskId;
        this.versionNumber = versionNumber;
        this.submittedBy = submittedBy;
        this.status = "PENDING";
    }

    public void decide(String decision, String comment, UUID reviewedBy) {
        this.status = decision;
        this.comment = comment;
        this.reviewedBy = reviewedBy;
        this.decidedAt = LocalDateTime.now();
    }

    public void markOutdated() {
        this.status = "OUTDATED";
    }

    public void cancel() {
        this.status = "CANCELLED";
    }

    @PrePersist
    private void setSubmittedAt() {
        submittedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getDocumentId() { return documentId; }
    public Long getTaskId() { return taskId; }
    public Integer getVersionNumber() { return versionNumber; }
    public String getStatus() { return status; }
    public UUID getSubmittedBy() { return submittedBy; }
    public UUID getReviewedBy() { return reviewedBy; }
    public String getComment() { return comment; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
}