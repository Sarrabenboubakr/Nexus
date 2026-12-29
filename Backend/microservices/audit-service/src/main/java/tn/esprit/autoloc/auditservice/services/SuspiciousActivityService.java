package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditSecurityRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SuspiciousActivityService {

    private static final String ACTION = "PROJECT_CREATED";
    private static final String TYPE = "PROJECT_BURST";
    private static final int THRESHOLD = 3;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final AuditLogRepository logRepository;
    private final AuditSecurityRepository securityRepository;
    private final RabbitTemplate rabbitTemplate;

    public synchronized void analyze(String eventId, String userId, String organizationId,
                                     String action, Instant occurredAt) {
        if (!ACTION.equals(action) || userId == null) {
            return;
        }

        Instant since = occurredAt.minus(WINDOW);
        long count = logRepository.countByUserIdAndActionAndCreatedAtBetweenAndChainIndexIsNotNull(
                userId, ACTION, since, occurredAt);

        if (count < THRESHOLD
                || securityRepository.existsByUserIdAndSecurityTypeAndDetectedAtAfter(userId, TYPE, since)) {
            return;
        }

        AuditSecurity alert = securityRepository.save(AuditSecurity.builder()
                .eventId(eventId)
                .userId(userId)
                .organizationId(organizationId)
                .securityType(TYPE)
                .severity("HIGH")
                .details("L'utilisateur " + userId + " a créé " + count + " projets en moins de 10 minutes")
                .detectedAt(occurredAt)
                .build());

        publish(alert);
    }

    private void publish(AuditSecurity alert) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("alertId", alert.getId());
        message.put("userId", "admin");
        message.put("title", "Alerte de sécurité");
        message.put("message", alert.getDetails());
        message.put("type", "SECURITY_ALERT");

        try {
            rabbitTemplate.convertAndSend("nexus.exchange", "alert.detected", message);
        } catch (AmqpException e) {
            log.error("Alerte {} enregistrée mais non envoyée", alert.getId(), e);
        }
    }
}