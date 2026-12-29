package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.auditservice.dto.TaskStatusChangedEvent;
import tn.esprit.autoloc.auditservice.entities.AuditEvent;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.repositories.AuditEventRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskStatusAuditService {

    public static final String EVENT_TYPE = "TASK_STATUS_CHANGED";
    public static final String SOURCE_SERVICE = "task-service";
    public static final String ENTITY_TYPE = "TASK";

    private final AuditEventRepository auditEventRepository;
    private final AuditLogRepository auditLogRepository;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Transactional
    public boolean recordTaskStatusChanged(TaskStatusChangedEvent event, String messageId) {
        String eventKey = resolveEventKey(event, messageId);

        if (auditEventRepository.existsById(eventKey) || auditLogRepository.existsByEventId(eventKey)) {
            log.info("Événement {} déjà enregistré (eventId={}), ignoré.", EVENT_TYPE, eventKey);
            return false;
        }

        String entityId = String.valueOf(event.taskId());
        Instant now = Instant.now();
        Instant occurredAt = event.occurredAt() != null ? event.occurredAt() : now;
        String eventData = jsonMapper.writeValueAsString(event);

        AuditEvent auditEvent = AuditEvent.builder()
                .id(eventKey)
                .eventType(EVENT_TYPE)
                .sourceService(SOURCE_SERVICE)
                .entityType(ENTITY_TYPE)
                .entityId(entityId)
                .eventData(eventData)
                .occurredAt(occurredAt)
                .receivedAt(now)
                .build();
        auditEventRepository.saveAndFlush(auditEvent);

        String description = String.format(
                "Task %s (projectId=%s) status changed from %s to %s",
                entityId,
                event.projectId(),
                event.oldStatus(),
                event.newStatus()
        );

        AuditLog auditLog = AuditLog.builder()
                .eventId(eventKey)
                .action(EVENT_TYPE)
                .entityType(ENTITY_TYPE)
                .entityId(entityId)
                .description(description)
                .createdAt(now)
                .build();
        auditLogRepository.saveAndFlush(auditLog);

        log.info("Audit enregistré pour taskId={} ({} -> {}), eventId={}",
                event.taskId(), event.oldStatus(), event.newStatus(), eventKey);
        return true;
    }

    public String resolveEventKey(TaskStatusChangedEvent event, String messageId) {
        if (messageId != null && !messageId.isBlank()) {
            String trimmed = messageId.trim();
            if (trimmed.length() <= 36) {
                return trimmed;
            }
            return sha256Prefix36(trimmed);
        }

        String payloadFingerprint = event.taskId() + "|"
                + event.projectId() + "|"
                + event.oldStatus() + "|"
                + event.newStatus() + "|"
                + (event.occurredAt() != null ? event.occurredAt().toString() : "");
        return sha256Prefix36(payloadFingerprint);
    }

    private String sha256Prefix36(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 36);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algorithme SHA-256 indisponible", ex);
        }
    }
}
