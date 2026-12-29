package tn.esprit.autoloc.auditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;

import java.time.Instant;
import java.util.List;

@Repository
public interface AuditSecurityRepository extends JpaRepository<AuditSecurity, String> {

    List<AuditSecurity> findBySeverity(String severity);

    @Query("select s from AuditSecurity s where s.userId = :userId and (s.status is null or s.status <> 'RESOLVED')")
    List<AuditSecurity> findOpenByUserId(@Param("userId") String userId);

    // Evite de creer deux alertes pour le meme evenement et le meme type
    boolean existsByEventIdAndSecurityType(String eventId, String securityType);

    // Evite de recreer une alerte d'acces tant que la precedente est ouverte
    boolean existsByOrganizationIdAndUserIdAndSecurityTypeAndStatus(
            String organizationId, String userId, String securityType, String status);

    // Une seule alerte de rafale par utilisateur et par fenetre
    boolean existsByUserIdAndSecurityTypeAndDetectedAtAfter(
            String userId, String securityType, Instant since);
}