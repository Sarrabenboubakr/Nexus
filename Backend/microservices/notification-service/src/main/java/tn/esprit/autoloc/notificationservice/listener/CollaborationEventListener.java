package tn.esprit.autoloc.notificationservice.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.notificationservice.config.NotificationRabbitConfig;
import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.event.DiscussionCreatedEvent;
import tn.esprit.autoloc.notificationservice.event.MentionEvent;
import tn.esprit.autoloc.notificationservice.repository.NotificationRepository;

@Component
public class CollaborationEventListener {

    private static final Logger log = LoggerFactory.getLogger(CollaborationEventListener.class);

    private final NotificationRepository repository;

    public CollaborationEventListener(NotificationRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = NotificationRabbitConfig.QUEUE_DISCUSSION)
    public void onDiscussionCreated(DiscussionCreatedEvent event) {
        saveOnce("discussion:" + event.discussionId(),
                new Notification(event.createdBy(), "Discussion créée",
                        "Votre discussion sur le projet " + event.projectId() + " est ouverte.",
                        "DISCUSSION_CREATED"));
    }

    @RabbitListener(queues = NotificationRabbitConfig.QUEUE_MENTION)
    public void onMention(MentionEvent event) {
        if (event.mentionedUserId().equals(event.authorId())) {
            return; // pas de notification pour soi-meme
        }
        saveOnce("mention:" + event.messageId() + ":" + event.mentionedUserId(),
                new Notification(event.mentionedUserId(), "Nouvelle mention",
                        "L'utilisateur " + event.authorId() + " vous a mentionné dans une discussion.",
                        "MENTION"));
    }

    // L'identifiant fixe evite les doublons si RabbitMQ relivre un message
    private void saveOnce(String id, Notification notification) {
        if (repository.existsById(id)) {
            return;
        }
        notification.setId(id);
        repository.save(notification);
        log.info("Notification {} creee pour {}", notification.getType(), notification.getUserId());
    }
}