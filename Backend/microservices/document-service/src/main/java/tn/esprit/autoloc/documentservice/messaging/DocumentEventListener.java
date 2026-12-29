package tn.esprit.autoloc.documentservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.documentservice.service.DocumentWorkflowService;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentEventListener {

    private final DocumentWorkflowService workflowService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "document.version.created.queue", durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.DOCUMENT_VERSION_CREATED))
    public void onDocumentVersionCreated(DocumentWorkflowEvent event) {
        workflowService.onDocumentVersionCreated(event);
        log.info("Nouvelle version traitée [documentId={}, version={}]", event.documentId(), event.versionNumber());
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "document.project.archived.queue", durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.PROJECT_ARCHIVED))
    public void onProjectArchived(NexusEvent event) {
        workflowService.archiveProject(Integer.valueOf(event.entityId()));
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "document.project.deleted.queue", durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.PROJECT_DELETED))
    public void onProjectDeleted(NexusEvent event) {
        workflowService.archiveProject(Integer.valueOf(event.entityId()));
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "document.organization.deleted.queue", durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.ORGANIZATION_DELETED))
    public void onOrganizationDeleted(NexusEvent event) {
        workflowService.archiveOrganization(UUID.fromString(event.entityId()));
    }
}