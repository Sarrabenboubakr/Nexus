package tn.esprit.autoloc.taskservice.event;

import java.time.Instant;

public record TaskStatusChangedEvent(
        Long taskId,
        Long projectId,
        String oldStatus,
        String newStatus,
        Instant occurredAt
) {
}
