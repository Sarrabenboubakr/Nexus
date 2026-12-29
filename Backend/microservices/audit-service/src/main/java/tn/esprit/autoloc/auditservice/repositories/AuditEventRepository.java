package tn.esprit.autoloc.auditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.autoloc.auditservice.entities.AuditEvent;

import java.util.Optional;

@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, String> {

    // Premier événement (le plus ancien) d'un type donné pour une entité : sert de référence
    Optional<AuditEvent> findFirstByEventTypeAndEntityIdOrderByOccurredAtAsc(String eventType, String entityId);
}