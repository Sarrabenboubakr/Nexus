package tn.esprit.autoloc.auditservice.dto;

import java.time.Instant;

public record TaskStatusChangedEvent(
        Long taskId,
        Long projectId,
        String oldStatus,
        String newStatus,
        Instant occurredAt
) {
}
