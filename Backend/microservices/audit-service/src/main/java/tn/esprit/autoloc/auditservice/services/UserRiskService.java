package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.auditservice.client.UserClient;
import tn.esprit.autoloc.auditservice.client.UserDto;
import tn.esprit.autoloc.auditservice.dto.UserRiskProfile;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditSecurityRepository;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserRiskService {

    private static final int WINDOW_DAYS = 30;
    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");
    private static final int WORK_START_HOUR = 7;   // inclus
    private static final int WORK_END_HOUR = 20;    // exclu
    private static final Set<String> SENSITIVE_ACTIONS = Set.of("DELETE", "EXPORT");

    private final UserClient userClient;
    private final AuditLogRepository logRepository;
    private final AuditSecurityRepository securityRepository;

    public UserRiskProfile evaluate(String userId) {
        // 1. Identité : appel synchrone à user-service (avec circuit breaker et fallback)
        UserDto user = userClient.getUserById(userId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur inconnu : " + userId);
        }
        boolean identityVerified = !user.degraded();

        // 2. Historique d'audit local
        Instant since = Instant.now().minus(WINDOW_DAYS, ChronoUnit.DAYS);
        List<AuditLog> logs = logRepository.findByUserIdAndCreatedAtAfter(userId, since);
        List<AuditSecurity> openAlerts = securityRepository.findOpenByUserId(userId);

        long failedLogins = logs.stream().filter(l -> "LOGIN_FAILED".equals(l.getAction())).count();
        long sensitive = logs.stream().filter(l -> SENSITIVE_ACTIONS.contains(l.getAction())).count();
        long offHours = logs.stream().filter(this::isOffHours).count();

        // 3. Score
        List<String> reasons = new ArrayList<>();
        int score = 0;

        int pointsLogin = (int) Math.min(failedLogins * 5L, 30L);
        if (failedLogins > 0) {
            reasons.add(failedLogins + " échec(s) de connexion (+" + pointsLogin + ")");
        }
        int pointsSensitive = (int) Math.min(sensitive * 4L, 30L);
        if (sensitive > 0) {
            reasons.add(sensitive + " action(s) sensible(s) : suppression ou export (+" + pointsSensitive + ")");
        }
        int pointsOffHours = (int) Math.min(offHours * 2L, 20L);
        if (offHours > 0) {
            reasons.add(offHours + " action(s) hors horaires de travail (+" + pointsOffHours + ")");
        }
        int pointsAlerts = Math.min(openAlerts.stream().mapToInt(a -> alertWeight(a.getSeverity())).sum(), 20);
        if (!openAlerts.isEmpty()) {
            reasons.add(openAlerts.size() + " alerte(s) de sécurité ouverte(s) (+" + pointsAlerts + ")");
        }
        score = Math.min(pointsLogin + pointsSensitive + pointsOffHours + pointsAlerts, 100);

        if (!identityVerified) {
            reasons.add("Identité non vérifiée : user-service indisponible (score calculé sur l'historique d'audit seul)");
        }
        if (reasons.isEmpty()) {
            reasons.add("Aucune activité suspecte sur " + WINDOW_DAYS + " jours");
        }

        String level = score >= 60 ? "HIGH" : score >= 30 ? "MEDIUM" : "LOW";

        return new UserRiskProfile(userId, user.firstName(), user.lastName(), user.email(),
                identityVerified, score, level, reasons, WINDOW_DAYS, Instant.now());
    }

    private boolean isOffHours(AuditLog entry) {
        if (entry.getCreatedAt() == null) return false;
        int hour = entry.getCreatedAt().atZone(ZONE).getHour();
        return hour < WORK_START_HOUR || hour >= WORK_END_HOUR;
    }

    private int alertWeight(String severity) {
        if (severity == null) return 2;
        return switch (severity.toUpperCase()) {
            case "CRITICAL" -> 15;
            case "HIGH" -> 10;
            case "MEDIUM" -> 5;
            default -> 2;
        };
    }
}