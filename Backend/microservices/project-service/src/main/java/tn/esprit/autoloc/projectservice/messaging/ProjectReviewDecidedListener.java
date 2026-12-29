package tn.esprit.autoloc.projectservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.projectservice.service.ProjectService;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectReviewDecidedListener {

    private final ProjectService projectService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = RabbitMQConstants.PROJECT_REVIEW_DECIDED_QUEUE, durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.REVIEW_DECIDED))
    public void onReviewDecided(DocumentWorkflowEvent event) {
        if (event.projectId() == null || event.validatedDocuments() == null || event.totalDocuments() == null) {
            log.warn("Review event lacks project progress data [eventId={}]", event.eventId());
            return;
        }
        projectService.updateProgress(event.projectId(), event.validatedDocuments(), event.totalDocuments());
        log.info("Progression du projet {} mise à jour après review", event.projectId());
    }
}