package tn.esprit.autoloc.notificationservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.notificationservice.service.NotificationService;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = "${app.rabbitmq.queue.project-completed:notification.project.completed.queue}")
    public void handleProjectCompleted(ProjectCompletedEvent event) {
        log.info("Received ProjectCompletedEvent {} for projectId={} (status={})",
                event.getEventId(), event.getProjectId(), event.getStatus());
        notificationService.notifyProjectCompleted(event);
    }
}
