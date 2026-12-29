package tn.esprit.autoloc.documentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.documentservice.model.DocumentPermission;

import java.util.UUID;
import java.util.Collection;

public interface DocumentPermissionRepository extends JpaRepository<DocumentPermission, UUID> {
    long deleteByDocument_IdIn(Collection<UUID> documentIds);
}