package tn.esprit.autoloc.documentservice.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.documentservice.model.Document;
import tn.esprit.autoloc.documentservice.model.DocumentVersion;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;

import java.time.Instant;
import java.util.UUID;

@Component
public class DocumentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public DocumentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReviewDecided(Document document, Long taskId, UUID reviewId, String decision,
                                    String comment, UUID performedBy, int validatedDocuments,
                                    int totalDocuments) {
        DocumentWorkflowEvent event = new DocumentWorkflowEvent(UUID.randomUUID().toString(),
                RabbitMQConstants.REVIEW_DECIDED, document.getId().toString(), document.getProjectServiceId(),
                document.getOrganizationId() == null ? null : document.getOrganizationId().toString(), taskId,
                reviewId.toString(), null, decision, comment,
                performedBy == null ? "system" : performedBy.toString(), validatedDocuments, totalDocuments,
                Instant.now().toString());
        rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE_NAME, RabbitMQConstants.REVIEW_DECIDED, event);
    }

    public void publishDocumentVersionCreated(Document document, DocumentVersion version) {
        DocumentWorkflowEvent event = new DocumentWorkflowEvent(UUID.randomUUID().toString(),
                RabbitMQConstants.DOCUMENT_VERSION_CREATED, document.getId().toString(), document.getProjectServiceId(),
                document.getOrganizationId() == null ? null : document.getOrganizationId().toString(), null,
                null, version.getVersionNumber(), null, null,
                version.getUploadedBy() == null ? "system" : version.getUploadedBy().toString(),
                null, null, Instant.now().toString());
        rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE_NAME,
                RabbitMQConstants.DOCUMENT_VERSION_CREATED, event);
    }
}