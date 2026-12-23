package tn.esprit.autoloc.auditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;

import java.util.List;

@Repository
public interface AuditSecurityRepository extends JpaRepository<AuditSecurity, String> {

    List<AuditSecurity> findBySeverity(String severity);

    @Query("select s from AuditSecurity s where s.userId = :userId and (s.status is null or s.status <> 'RESOLVED')")
    List<AuditSecurity> findOpenByUserId(@Param("userId") String userId);

    // Évite de créer deux alertes pour le même événement et le même type
    boolean existsByEventIdAndSecurityType(String eventId, String securityType);
    // Évite de recréer une alerte d'accès tant que la précédente est ouverte
    boolean existsByOrganizationIdAndUserIdAndSecurityTypeAndStatus(
            String organizationId, String userId, String securityType, String status);
}