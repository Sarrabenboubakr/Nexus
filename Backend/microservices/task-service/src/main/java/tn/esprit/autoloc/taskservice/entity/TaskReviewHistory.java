package tn.esprit.autoloc.taskservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "task_review_history")
public class TaskReviewHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "review_id", nullable = false, unique = true)
    private UUID reviewId;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "document_id", nullable = false)
    private String documentId;

    @Column(nullable = false, length = 30)
    private String decision;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "performed_by")
    private String performedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TaskReviewHistory() {
    }

    public TaskReviewHistory(UUID reviewId, Long taskId, String documentId,
                            String decision, String comment, String performedBy) {
        this.reviewId = reviewId;
        this.taskId = taskId;
        this.documentId = documentId;
        this.decision = decision;
        this.comment = comment;
        this.performedBy = performedBy;
    }

    @PrePersist
    private void setCreatedAt() {
        createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getReviewId() { return reviewId; }
    public Long getTaskId() { return taskId; }
    public String getDocumentId() { return documentId; }
    public String getDecision() { return decision; }
    public String getComment() { return comment; }
    public String getPerformedBy() { return performedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}