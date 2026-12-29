package tn.esprit.autoloc.collaborationservice.business.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.collaborationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.collaborationservice.entity.Discussion;
import tn.esprit.autoloc.collaborationservice.entity.Message;
import tn.esprit.autoloc.collaborationservice.event.TaskCompletedEvent;
import tn.esprit.autoloc.collaborationservice.repository.DiscussionRepository;
import tn.esprit.autoloc.collaborationservice.repository.MessageRepository;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;

// ASYNC 3 : une tache terminee est annoncee dans les discussions ouvertes du projet
@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventListener {

    private final CollaborationService crudService;
    private final DiscussionRepository discussionRepository;
    private final MessageRepository messageRepository;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TASK_COMPLETED)
    public void handleTaskCompleted(TaskCompletedEvent event) {
        log.info("Tache terminee recue : {} (projet {})", event.getTaskName(), event.getProjectId());
        String content = "La tâche '" + event.getTaskName() + "' (réf. " + event.getTaskId()
                + ") a été terminée par " + event.getCompletedBy();

        for (Discussion discussion : discussionRepository.findByProjectIdAndClosedFalse(event.getProjectId())) {
            if (messageRepository.existsByDiscussionIdAndAuthorIdAndContent(
                    discussion.getId(), "SYSTEM_BOT", content)) {
                continue;
            }
            Message message = new Message();
            message.setAuthorId("SYSTEM_BOT");
            message.setContent(content);
            crudService.addMessage(discussion.getId(), message);
            log.info("Message systeme ajoute a la discussion {}", discussion.getId());
        }
    }
}
