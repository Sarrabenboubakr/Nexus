package tn.esprit.autoloc.auditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.autoloc.auditservice.entities.AuditLog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {

    List<AuditLog> findByUserId(String userId);

    List<AuditLog> findByUserIdAndCreatedAtAfter(String userId, Instant since);

    List<AuditLog> findByOrganizationId(String organizationId);

    boolean existsByEventId(String eventId);

    Optional<AuditLog> findFirstByChainIndexIsNotNullOrderByChainIndexDesc();

    List<AuditLog> findByChainIndexIsNotNullOrderByChainIndexAsc();

    long countByUserIdAndActionAndCreatedAtBetweenAndChainIndexIsNotNull(
            String userId, String action, Instant from, Instant to);
}