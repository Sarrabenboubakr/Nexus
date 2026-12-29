package tn.esprit.autoloc.projectservice.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
public class ProjectEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public ProjectEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void projectCreated(Long id) {
        projectCreated(id, "system");
    }

    public void projectCreated(Long id, String performedBy) {
        send(RabbitMQConstants.PROJECT_CREATED, id, performedBy);
    }

    public void projectClosed(Long id) {
        projectClosed(id, "system");
    }

    public void projectClosed(Long id, String performedBy) {
        send(RabbitMQConstants.PROJECT_CLOSED, id, performedBy);
    }

    public void projectDeleted(Long id, String performedBy) {
        send(RabbitMQConstants.PROJECT_DELETED, id, performedBy);
    }

    public void projectArchived(Long id, String performedBy) {
        send(RabbitMQConstants.PROJECT_ARCHIVED, id, performedBy);
    }

    private void send(String key, Long id, String performedBy) {
        String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy : "system";
        NexusEvent event = new NexusEvent(
                UUID.randomUUID().toString(),
                key,
                String.valueOf(id),
                actor,
                Instant.now().toString()
        );
        rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE_NAME, key, event);
        log.info("Événement RabbitMQ publié [exchange={}, key={}, entityId={}, performedBy={}]",
                RabbitMQConstants.EXCHANGE_NAME, key, id, actor);
    }
}
