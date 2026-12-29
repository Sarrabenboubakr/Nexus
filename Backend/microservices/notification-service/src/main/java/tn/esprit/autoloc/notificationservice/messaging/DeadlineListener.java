package tn.esprit.autoloc.notificationservice.messaging;

import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

@Component
public class DeadlineListener {

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = RabbitMQConstants.NOTIFICATION_TASK_DEADLINE_QUEUE, durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = {RabbitMQConstants.TASK_DEADLINE_NEAR, RabbitMQConstants.TASK_OVERDUE}))
    public void receive(NexusEvent event) {
        System.out.println(event.eventType() + " : tâche " + event.entityId());
    }
}