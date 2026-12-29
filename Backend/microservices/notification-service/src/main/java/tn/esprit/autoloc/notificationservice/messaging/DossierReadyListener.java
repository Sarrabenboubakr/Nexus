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
public class DossierReadyListener {

    private final NotificationRepository repository;

    public DossierReadyListener(NotificationRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "notification.dossier.queue", durable = "true"),
            exchange = @Exchange(name = "nexus.exchange", type = "topic"),
            key = "dossier.ready"))
    public void onDossierReady(Message amqpMessage) {
        Object body = new JacksonJsonMessageConverter().fromMessage(amqpMessage);

        if (!(body instanceof Map<?, ?> data)
                || data.get("exportId") == null || data.get("status") == null) {
            throw new AmqpRejectAndDontRequeueException("Message de dossier incomplet");
        }

        String id = "dossier-" + data.get("exportId");
        if (repository.existsById(id)) {
            return;
        }

        String text = "COMPLETED".equals(data.get("status"))
                ? "Le dossier de conformité " + data.get("exportId") + " est prêt"
                : "La génération du dossier " + data.get("exportId") + " a échoué";

        Notification notification = new Notification(
                "admin", "Dossier de conformité", text, "COMPLIANCE_DOSSIER");
        notification.setId(id);
        repository.save(notification);
    }
}