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
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventListener {

    private final CollaborationService crudService;
    private final DiscussionRepository discussionRepository; //  On injecte le repository

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TASK_COMPLETED)
    public void handleTaskCompleted(TaskCompletedEvent event) {
        log.info(" Événement reçu : La tâche '{}' du projet {} a été terminée par {}",
                event.getTaskName(), event.getProjectId(), event.getCompletedBy());

        try {
            // 1. On cherche la vraie discussion liée à ce projet
            Discussion discussion = discussionRepository.findByProjectId(event.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Aucune discussion liée au projet : " + event.getProjectId()));

            // 2. On crée le message système
            Message systemMessage = new Message();
            systemMessage.setDiscussionId(discussion.getId()); //  On utilise le vrai ID !
            systemMessage.setAuthorId("SYSTEM_BOT");
            systemMessage.setContent("La tâche '" + event.getTaskName() + "' a été terminée par " + event.getCompletedBy());
            systemMessage.setSentAt(LocalDateTime.now());

            // 3. On sauvegarde
            crudService.addMessage(discussion.getId(), systemMessage);
            log.info("Message système ajouté avec succès à la discussion {}", discussion.getId());

        } catch (Exception e) {
            //  On catch l'erreur pour éviter que RabbitMQ ne re-essaie 1000 fois
            log.error(" Impossible de traiter l'événement de la tâche {} : {}", event.getTaskId(), e.getMessage());
        }
    }
}