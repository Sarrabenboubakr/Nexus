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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "document_task_links", uniqueConstraints =
        @UniqueConstraint(name = "uk_document_task_link", columnNames = {"document_id", "task_id"}))
public class DocumentTaskLink {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_document_task_link_document"))
    @JsonIgnore
    private Document document;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected DocumentTaskLink() {
    }

    public DocumentTaskLink(Document document, Long taskId) {
        this.document = document;
        this.taskId = taskId;
    }

    @PrePersist
    private void setCreatedAt() {
        createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getDocumentId() { return document == null ? null : document.getId(); }
    public Long getTaskId() { return taskId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}