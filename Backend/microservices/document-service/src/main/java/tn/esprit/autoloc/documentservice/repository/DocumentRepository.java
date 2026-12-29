package tn.esprit.autoloc.documentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.documentservice.model.Document;

import java.util.UUID;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByProjectServiceId(Integer projectServiceId);
    List<Document> findByOrganizationId(UUID organizationId);
    long countByProjectServiceIdAndStatusIgnoreCase(Integer projectServiceId, String status);
    long countByProjectServiceIdAndStatusNotIgnoreCase(Integer projectServiceId, String status);
}