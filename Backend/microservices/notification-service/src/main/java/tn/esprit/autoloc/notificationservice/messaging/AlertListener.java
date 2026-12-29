package tn.esprit.autoloc.notificationservice.messaging;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.repository.NotificationRepository;

import java.util.Map;

@Component
public class AlertListener {

    private final NotificationRepository repository;

    public AlertListener(NotificationRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "notification.alert.queue", durable = "true"),
            exchange = @Exchange(name = "nexus.exchange", type = "topic"),
            key = "alert.detected"))
    public void onAlert(Message amqpMessage) {
        Object body = new JacksonJsonMessageConverter().fromMessage(amqpMessage);

        if (!(body instanceof Map<?, ?> data)
                || data.get("alertId") == null || data.get("userId") == null) {
            throw new AmqpRejectAndDontRequeueException("Message d'alerte incomplet");
        }

        String id = "alert-" + data.get("alertId");
        if (repository.existsById(id)) {
            return;
        }

        Notification notification = new Notification(
                data.get("userId").toString(),
                String.valueOf(data.get("title")),
                String.valueOf(data.get("message")),
                String.valueOf(data.get("type")));
        notification.setId(id);
        repository.save(notification);
    }
}