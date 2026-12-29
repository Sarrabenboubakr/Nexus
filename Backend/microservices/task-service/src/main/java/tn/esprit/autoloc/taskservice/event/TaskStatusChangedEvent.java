package tn.esprit.autoloc.taskservice.event;

import java.time.Instant;
import java.util.UUID;

public record TaskStatusChangedEvent(
        UUID taskId,
        UUID projectId,
        String oldStatus,
        String newStatus,
        Instant occurredAt
) {
}
