package tn.esprit.autoloc.collaborationservice.business.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.collaborationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.collaborationservice.client.ProjectClient;
import tn.esprit.autoloc.collaborationservice.dto.ProjectDTO;
import tn.esprit.autoloc.collaborationservice.entity.Message;
import tn.esprit.autoloc.collaborationservice.event.DiscussionCreatedEvent;
import tn.esprit.autoloc.collaborationservice.repository.DiscussionRepository;
import tn.esprit.autoloc.collaborationservice.repository.MessageRepository;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;

@Component
@RequiredArgsConstructor
@Slf4j
public class DiscussionEventListener {

    private final CollaborationService crudService;
    private final DiscussionRepository discussionRepository;
    private final MessageRepository messageRepository;
    private final ProjectClient projectClient;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_DISCUSSION_CREATED)
    public void handleDiscussionCreated(DiscussionCreatedEvent event) {
        discussionRepository.findById(event.getDiscussionId())
                .filter(d -> !Boolean.TRUE.equals(d.getClosed()))   // ← getClosed(), pas isClosed()
                .ifPresent(discussion -> {
                    String content = "Discussion « " + discussion.getTitre() + " » ouverte pour le projet "
                            + projectName(event.getProjectId()) + ".";
                    if (messageRepository.existsByDiscussionIdAndAuthorIdAndContent(
                            discussion.getId(), "SYSTEM_BOT", content)) {
                        return;
                    }
                    Message message = new Message();
                    message.setAuthorId("SYSTEM_BOT");
                    message.setContent(content);
                    crudService.addMessage(discussion.getId(), message);
                    log.info("Message d'ouverture ajoute a la discussion {}", discussion.getId());
                });
    }

    private String projectName(String projectId) {
        try {
            ProjectDTO project = projectClient.getProjectById(projectId);
            return project != null && project.getName() != null ? project.getName() : projectId;
        } catch (Exception e) {
            log.warn("Project Service indisponible : {}", e.getMessage());
            return projectId;
        }
    }
}