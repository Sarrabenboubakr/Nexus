package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditSecurityRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/audit/dev")
@RequiredArgsConstructor
public class DevSeedController {

    private final AuditLogRepository logRepository;
    private final AuditSecurityRepository securityRepository;

    @PostMapping("/seed-risk/{userId}")
    public String seed(@PathVariable String userId) {
        Instant now = Instant.now();
        ZoneId zone = ZoneId.of("Africa/Tunis");

        for (int i = 1; i <= 4; i++) {
            logRepository.save(AuditLog.builder().userId(userId).action("LOGIN_FAILED")
                    .entityType("USER").entityId(userId).description("Échec de connexion")
                    .createdAt(now.minus(i, ChronoUnit.HOURS)).build());
        }
        for (int i = 1; i <= 2; i++) {
            logRepository.save(AuditLog.builder().userId(userId).action("DELETE")
                    .entityType("DOCUMENT").description("Suppression de document")
                    .createdAt(now.minus(i, ChronoUnit.DAYS)).build());
        }
        logRepository.save(AuditLog.builder().userId(userId).action("EXPORT")
                .entityType("DOCUMENT").description("Export de documents")
                .createdAt(now.minus(2, ChronoUnit.DAYS)).build());

        Instant night = LocalDate.now(zone).minusDays(1).atTime(2, 30).atZone(zone).toInstant();
        logRepository.save(AuditLog.builder().userId(userId).action("UPDATE")
                .entityType("PROJECT").description("Modification hors horaires")
                .createdAt(night).build());

        securityRepository.save(AuditSecurity.builder().userId(userId).securityType("BRUTE_FORCE")
                .severity("HIGH").ipAddress("10.0.0.5").details("Tentatives répétées").build());

        return "Données de test créées pour " + userId;
    }
}