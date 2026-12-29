package tn.esprit.autoloc.documentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.documentservice.model.DocumentTaskLink;

import java.util.List;
import java.util.UUID;

public interface DocumentTaskLinkRepository extends JpaRepository<DocumentTaskLink, UUID> {
    boolean existsByDocument_IdAndTaskId(UUID documentId, Long taskId);
    List<DocumentTaskLink> findByDocument_Id(UUID documentId);
}