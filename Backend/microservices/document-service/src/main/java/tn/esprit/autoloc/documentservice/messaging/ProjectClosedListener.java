package tn.esprit.autoloc.documentservice.messaging;

import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

@Component
public class ProjectClosedListener {

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "document.project.closed.queue", durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.PROJECT_CLOSED))
    public void receive(NexusEvent event) {
        System.out.println("Archiver les documents du projet " + event.entityId());
    }
}
