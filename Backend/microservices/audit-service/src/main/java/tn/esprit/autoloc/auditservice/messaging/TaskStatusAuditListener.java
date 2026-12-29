package tn.esprit.autoloc.auditservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.auditservice.config.RabbitMQConfig;
import tn.esprit.autoloc.auditservice.dto.TaskStatusChangedEvent;
import tn.esprit.autoloc.auditservice.services.TaskStatusAuditService;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskStatusAuditListener {

    private final TaskStatusAuditService taskStatusAuditService;

    @RabbitListener(queues = RabbitMQConfig.TASK_STATUS_CHANGED_QUEUE)
    public void onTaskStatusChanged(
            TaskStatusChangedEvent event,
            @Header(name = AmqpHeaders.MESSAGE_ID, required = false) String messageId
    ) {
        if (event == null || event.taskId() == null) {
            log.warn("Événement task.status.changed invalide ignoré : {}", event);
            return;
        }

        try {
            taskStatusAuditService.recordTaskStatusChanged(event, messageId);
        } catch (DataIntegrityViolationException ex) {
            log.info("Doublon concurrent détecté pour taskId={} (messageId={}), ignoré.",
                    event.taskId(), messageId);
        }
    }
}
