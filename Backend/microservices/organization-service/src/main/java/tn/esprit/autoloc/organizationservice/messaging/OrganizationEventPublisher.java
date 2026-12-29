package tn.esprit.autoloc.organizationservice.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

import java.time.Instant;
import java.util.UUID;

@Component
public class OrganizationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public OrganizationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void organizationDeleted(UUID organizationId) {
        NexusEvent event = new NexusEvent(UUID.randomUUID().toString(),
                RabbitMQConstants.ORGANIZATION_DELETED, organizationId.toString(), "system", Instant.now().toString());
        rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE_NAME,
                RabbitMQConstants.ORGANIZATION_DELETED, event);
    }
}