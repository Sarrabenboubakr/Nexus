package tn.esprit.autoloc.taskservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.autoloc.taskservice.config.RabbitMQConfig;
import tn.esprit.autoloc.taskservice.event.TaskStatusChangedEvent;

import java.util.UUID;

@Component
public class TaskStatusEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TaskStatusEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public TaskStatusEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskStatusChanged(TaskStatusChangedEvent event) {
        String messageId = UUID.randomUUID().toString();
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.TASK_STATUS_CHANGED_ROUTING_KEY,
                    event,
                    message -> {
                        message.getMessageProperties().setMessageId(messageId);
                        message.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                        message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        message.getMessageProperties().getHeaders().remove("__TypeId__");
                        return message;
                    }
            );
            log.info("Événement task.status.changed publié : taskId={}, {} -> {}, messageId={}",
                    event.taskId(), event.oldStatus(), event.newStatus(), messageId);
        } catch (AmqpException ex) {
            log.error("Échec de publication RabbitMQ pour taskId={} ({} -> {}), messageId={}",
                    event.taskId(), event.oldStatus(), event.newStatus(), messageId, ex);
        }
    }
}
