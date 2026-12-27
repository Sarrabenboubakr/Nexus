package tn.esprit.autoloc.projectservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.projectservice.entity.Project;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void projectCreated(Project p) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventId", UUID.randomUUID().toString());
        message.put("action", "PROJECT_CREATED");
        message.put("userId", p.getCreatedBy() == null ? null : p.getCreatedBy().toString());
        message.put("organizationId", p.getOrganizationId() == null ? null : p.getOrganizationId().toString());
        message.put("entityType", "PROJECT");
        message.put("entityId", p.getId().toString());
        message.put("description", "Projet créé : " + p.getName());
        message.put("occurredAt", Instant.now().toString());

        try {
            rabbitTemplate.send("nexus.exchange", "project.created",
                    new JacksonJsonMessageConverter().toMessage(message, new MessageProperties()));
        } catch (AmqpException e) {
            log.error("Message project.created non envoyé pour le projet {}", p.getId(), e);
        }
    }
}