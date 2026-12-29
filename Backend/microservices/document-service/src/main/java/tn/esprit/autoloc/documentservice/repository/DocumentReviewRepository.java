package tn.esprit.autoloc.documentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.documentservice.model.DocumentReview;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DocumentReviewRepository extends JpaRepository<DocumentReview, UUID> {
    List<DocumentReview> findByDocument_IdAndStatusIn(UUID documentId, Collection<String> statuses);
    List<DocumentReview> findByTaskIdOrderBySubmittedAtDesc(Long taskId);
}