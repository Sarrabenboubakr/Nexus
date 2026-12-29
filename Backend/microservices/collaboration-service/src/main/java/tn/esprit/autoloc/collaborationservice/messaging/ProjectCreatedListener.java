package tn.esprit.autoloc.collaborationservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.NexusEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectCreatedListener {

    private final CollaborationService collaborationService;

    @RabbitListener(queues = RabbitMQConstants.COLLABORATION_PROJECT_CREATED_QUEUE)
    public void onProjectCreated(NexusEvent event) {
        log.info("Événement project.created reçu [eventId={}, projectId={}, performedBy={}]",
                event.eventId(), event.entityId(), event.performedBy());
        collaborationService.initializeProjectDiscussion(event.entityId(), event.performedBy());
    }
}
