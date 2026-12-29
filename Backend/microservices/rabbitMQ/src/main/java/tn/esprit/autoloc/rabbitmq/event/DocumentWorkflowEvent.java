package tn.esprit.autoloc.rabbitmq.event;

public record DocumentWorkflowEvent(
        String eventId,
        String eventType,
        String documentId,
        Integer projectId,
        String organizationId,
        Long taskId,
        String reviewId,
        Integer versionNumber,
        String decision,
        String comment,
        String performedBy,
        Integer validatedDocuments,
        Integer totalDocuments,
        String timestamp
) {
}