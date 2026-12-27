package tn.esprit.autoloc.projectservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.projectservice.config.RabbitMQConfig;
import tn.esprit.autoloc.projectservice.entity.Project;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectEventPublisher {

    private static final MessagePostProcessor PERSISTENT_MESSAGE = message -> {
        message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        return message;
    };

    private final RabbitTemplate rabbitTemplate;

    public void publishProjectCreated(Project project) {
        ProjectCreatedEvent event = new ProjectCreatedEvent(
                UUID.randomUUID().toString(),
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getOrganizationId(),
                project.getCreatedBy(),
                project.getCreatedAt() != null ? project.getCreatedAt() : LocalDateTime.now()
        );
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_CREATED,
                event,
                PERSISTENT_MESSAGE
        );
        log.info("Published ProjectCreatedEvent {} for projectId={}", event.getEventId(), project.getId());
    }

    public void publishProjectCompleted(Project project, String previousStatus, List<String> recipientUserIds) {
        ProjectCompletedEvent event = new ProjectCompletedEvent(
                UUID.randomUUID().toString(),
                project.getId(),
                project.getName(),
                project.getOrganizationId(),
                previousStatus,
                project.getStatus(),
                project.getCreatedBy(),
                recipientUserIds,
                LocalDateTime.now()
        );
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_COMPLETED,
                event,
                PERSISTENT_MESSAGE
        );
        log.info("Published ProjectCompletedEvent {} for projectId={} (status={})",
                event.getEventId(), project.getId(), project.getStatus());
    }
}
