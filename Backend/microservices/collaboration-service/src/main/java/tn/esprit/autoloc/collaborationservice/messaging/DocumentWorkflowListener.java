package tn.esprit.autoloc.collaborationservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentWorkflowListener {

    private final CollaborationService collaborationService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = RabbitMQConstants.COLLABORATION_REVIEW_DECIDED_QUEUE, durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.REVIEW_DECIDED))
    public void onReviewDecided(DocumentWorkflowEvent event) {
        String content = "Review du document " + event.documentId() + " pour la tâche " + event.taskId()
                + " : " + event.decision()
                + (event.comment() == null || event.comment().isBlank() ? "" : " — " + event.comment());
        collaborationService.addDocumentWorkflowMessage(event, content);
        log.info("Message de décision ajouté à la discussion du projet {}", event.projectId());
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = RabbitMQConstants.COLLABORATION_DOCUMENT_VERSION_CREATED_QUEUE,
                    durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.DOCUMENT_VERSION_CREATED))
    public void onDocumentVersionCreated(DocumentWorkflowEvent event) {
        String content = "Nouvelle version " + event.versionNumber() + " créée pour le document "
                + event.documentId() + "; les reviews en cours sont périmées.";
        collaborationService.addDocumentWorkflowMessage(event, content);
        log.info("Message de nouvelle version ajouté à la discussion du projet {}", event.projectId());
    }
}