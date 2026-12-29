
package tn.esprit.autoloc.projectservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.stereotype.Component;

import tn.esprit.autoloc.projectservice.entity.Project;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    // 1. Publier un événement lorsqu'un projet est créé
    public void projectCreated(Project p) {

        Map<String, Object> message = new LinkedHashMap<>();

        message.put("eventId", UUID.randomUUID().toString());
        message.put("action", "PROJECT_CREATED");
        message.put("userId",
                p.getCreatedBy() == null ? null : p.getCreatedBy().toString());
        message.put("organizationId",
                p.getOrganizationId() == null ? null : p.getOrganizationId().toString());
        message.put("entityType", "PROJECT");
        message.put("entityId", p.getId().toString());
        message.put("description", "Projet créé : " + p.getName());
        message.put("occurredAt", Instant.now().toString());

        try {
            rabbitTemplate.send(
                    RabbitMQConstants.EXCHANGE_NAME,
                    "project.created",
                    new JacksonJsonMessageConverter().toMessage(
                            message,
                            new MessageProperties()
                    )
            );

            log.info("Événement project.created publié pour le projet {}", p.getId());

        } catch (AmqpException e) {
            log.error(
                    "Message project.created non envoyé pour le projet {}",
                    p.getId(),
                    e
            );
        }
    }

    // 2. Création d'un projet avec un identifiant
    public void projectCreated(Long id) {
    public void projectCreated(UUID id) {
        projectCreated(id, "system");
    }

    public void projectCreated(UUID id, String performedBy) {
        send(RabbitMQConstants.PROJECT_CREATED, id, performedBy);
    }

    // 3. Fermeture d'un projet
    public void projectClosed(Long id) {
    public void projectClosed(UUID id) {
        projectClosed(id, "system");
    }

    public void projectClosed(UUID id, String performedBy) {
        send(RabbitMQConstants.PROJECT_CLOSED, id, performedBy);
    }

    // 4. Méthode commune pour envoyer les événements RabbitMQ
    private void send(String key, Long id, String performedBy) {

        String actor = (performedBy != null && !performedBy.isBlank())
                ? performedBy
                : "system";

    private void send(String key, UUID id, String performedBy) {
        String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy : "system";
        NexusEvent event = new NexusEvent(
                UUID.randomUUID().toString(),
                key,
                String.valueOf(id),
                actor,
                Instant.now().toString()
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_NAME,
                key,
                event
        );

        log.info(
                "Événement RabbitMQ publié [exchange={}, key={}, entityId={}, performedBy={}]",
                RabbitMQConstants.EXCHANGE_NAME,
                key,
                id,
                actor
        );
    }
}
