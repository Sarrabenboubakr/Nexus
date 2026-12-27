package tn.esprit.autoloc.auditservice.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.auditservice.config.AuditMessagingConfig;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.services.AuditChainService;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class AuditEventListener {

    private final AuditChainService chainService;

    @RabbitListener(queues = AuditMessagingConfig.JOURNAL_QUEUE)
    public void onMessage(Map<String, Object> message) {
        if (message.get("action") == null || message.get("eventId") == null) {
            throw new AmqpRejectAndDontRequeueException("Message d'audit incomplet");
        }
        chainService.append(AuditLog.builder()
                .eventId(text(message, "eventId"))
                .userId(text(message, "userId"))
                .organizationId(text(message, "organizationId"))
                .action(text(message, "action"))
                .entityType(text(message, "entityType"))
                .entityId(text(message, "entityId"))
                .description(text(message, "description"))
                .build());
    }

    private String text(Map<String, Object> message, String key) {
        Object value = message.get(key);
        return value == null ? null : value.toString();
    }
}