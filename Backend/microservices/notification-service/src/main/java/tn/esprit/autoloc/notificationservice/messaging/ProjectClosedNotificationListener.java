package tn.esprit.autoloc.notificationservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.notificationservice.service.NotificationService;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectClosedNotificationListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConstants.NOTIFICATION_PROJECT_CLOSED_QUEUE)
    public void onProjectClosed(NexusEvent event) {
        log.info("Événement project.closed reçu [eventId={}, projectId={}, performedBy={}]",
                event.eventId(), event.entityId(), event.performedBy());
        notificationService.createProjectDoneNotification(event.entityId(), event.performedBy());
    }
}
