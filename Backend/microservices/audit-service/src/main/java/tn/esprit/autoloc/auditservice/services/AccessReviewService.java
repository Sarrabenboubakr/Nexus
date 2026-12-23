package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.auditservice.client.*;
import tn.esprit.autoloc.auditservice.dto.AccessReviewReport;
import tn.esprit.autoloc.auditservice.dto.AccessReviewReport.Finding;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;
import tn.esprit.autoloc.auditservice.repositories.AuditSecurityRepository;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccessReviewService {

    private static final Set<String> STRONG_PERMISSIONS = Set.of("WRITE", "EDIT", "DELETE", "ADMIN", "OWNER");

    private final OrganizationClient organizationClient;
    private final UserClient userClient;
    private final DocumentPermissionClient permissionClient;
    private final AuditSecurityRepository securityRepository;

    public AccessReviewReport review(String organizationId) {
        // 1. Collecte des données dans les autres microservices
        OrganizationDto organization = organizationClient.getOrganization(organizationId);
        if (organization == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Organisation introuvable : " + organizationId);
        }
        List<MemberDto> members = organizationClient.listMembers(organizationId);
        Map<String, List<DocumentPermissionDto>> byUser = permissionClient.listPermissions().stream()
                .filter(p -> p.userId() != null)
                .collect(Collectors.groupingBy(DocumentPermissionDto::userId));

        List<Finding> findings = new ArrayList<>();
        List<String> unverified = new ArrayList<>();
        Set<String> invalid = new HashSet<>();       // comptes fantômes ou désactivés
        Set<String> nonCompliant = new HashSet<>();

        // 2. Règles sur les comptes : fantôme et accès résiduel
        for (MemberDto member : members) {
            String userId = member.userId();
            List<DocumentPermissionDto> owned = byUser.getOrDefault(userId, List.of());
            UserDto user = userClient.getUserById(userId);

            if (user == null) {
                invalid.add(userId);
                nonCompliant.add(userId);
                findings.add(new Finding("GHOST_ACCOUNT", owned.isEmpty() ? "HIGH" : "CRITICAL",
                        userId, member.status(),
                        "Membre sans compte dans user-service, " + owned.size() + " permission(s) sur des documents",
                        documentIds(owned)));
                continue;
            }
            if (Boolean.TRUE.equals(user.degraded())) {
                unverified.add(userId);
            }
            if (!"ACTIVE".equalsIgnoreCase(member.status())) {
                invalid.add(userId);
                if (!owned.isEmpty()) {
                    nonCompliant.add(userId);
                    boolean strong = owned.stream().anyMatch(p -> p.permissionType() != null
                            && STRONG_PERMISSIONS.contains(p.permissionType().toUpperCase()));
                    findings.add(new Finding("RESIDUAL_ACCESS", strong ? "CRITICAL" : "HIGH",
                            userId, member.status(),
                            "Membre désactivé qui garde " + owned.size() + " permission(s)",
                            documentIds(owned)));
                }
            }
        }

        // 3. Règles sur l'attribution des permissions
        for (MemberDto member : members) {
            String userId = member.userId();
            List<DocumentPermissionDto> owned = byUser.getOrDefault(userId, List.of());

            List<DocumentPermissionDto> selfGranted = owned.stream()
                    .filter(p -> userId.equals(p.grantedBy()))
                    .toList();
            if (!selfGranted.isEmpty()) {
                nonCompliant.add(userId);
                findings.add(new Finding("SELF_GRANTED", "MEDIUM", userId, member.status(),
                        "Permission(s) que le membre s'est accordée(s) lui-même (séparation des rôles)",
                        documentIds(selfGranted)));
            }

            List<DocumentPermissionDto> badGrantor = owned.stream()
                    .filter(p -> p.grantedBy() != null && !userId.equals(p.grantedBy())
                            && invalid.contains(p.grantedBy()))
                    .toList();
            if (!badGrantor.isEmpty()) {
                nonCompliant.add(userId);
                findings.add(new Finding("GRANTED_BY_INVALID_ACCOUNT", "MEDIUM", userId, member.status(),
                        "Permission(s) accordée(s) par un compte fantôme ou désactivé",
                        documentIds(badGrantor)));
            }
        }

        // 4. Alertes et score de conformité
        int alerts = 0;
        for (Finding finding : findings) {
            if (raiseAlert(organizationId, finding)) alerts++;
        }

        long verified = members.stream().filter(m -> !unverified.contains(m.userId())).count();
        long compliant = members.stream()
                .filter(m -> !unverified.contains(m.userId()) && !nonCompliant.contains(m.userId()))
                .count();
        int score = verified == 0
                ? (members.isEmpty() ? 100 : 0)
                : (int) Math.round(100.0 * compliant / verified);

        return new AccessReviewReport(organizationId, organization.name(), Instant.now(),
                unverified.isEmpty(), members.size(), (int) compliant, score, alerts, findings, unverified);
    }

    /** Seules les anomalies HIGH et CRITICAL créent une alerte, sans doublon. */
    private boolean raiseAlert(String organizationId, Finding finding) {
        if ("MEDIUM".equals(finding.severity())) return false;
        String type = "ACCESS_REVIEW_" + finding.type();
        if (securityRepository.existsByOrganizationIdAndUserIdAndSecurityTypeAndStatus(
                organizationId, finding.userId(), type, "OPEN")) {
            return false;
        }
        securityRepository.save(AuditSecurity.builder()
                .organizationId(organizationId)
                .userId(finding.userId())
                .securityType(type)
                .severity(finding.severity())
                .details(finding.message() + " ; documents : " + finding.documentIds())
                .build());
        return true;
    }

    private static List<String> documentIds(List<DocumentPermissionDto> permissions) {
        return permissions.stream()
                .map(DocumentPermissionDto::documentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}