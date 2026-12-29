package tn.esprit.autoloc.rabbitmq.event;

public record NexusEvent(
        String eventId,
        String eventType,
        String entityId,
        String performedBy,
        String timestamp
) {
}
