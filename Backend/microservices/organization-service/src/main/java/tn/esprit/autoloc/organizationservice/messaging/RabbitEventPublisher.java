package tn.esprit.autoloc.organizationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RabbitEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public RabbitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Envoi seulement apres l'enregistrement en base
    @TransactionalEventListener(fallbackExecution = true)
    public void publish(OrganizationEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, event.type(), event);
            log.info("Evenement publie : {} {}", event.type(), event.data());
        } catch (AmqpException e) {
            log.error("RabbitMQ indisponible, evenement non envoye : {}", event, e);
        }
    }
}