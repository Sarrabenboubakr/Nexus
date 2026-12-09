package tn.esprit.autoloc.collaborationservice.business;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.collaborationservice.client.ProjectClient;
import tn.esprit.autoloc.collaborationservice.client.UserClient;
import tn.esprit.autoloc.collaborationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.collaborationservice.dto.ProjectDTO;
import tn.esprit.autoloc.collaborationservice.dto.UserDTO;
import tn.esprit.autoloc.collaborationservice.entity.Discussion;
import tn.esprit.autoloc.collaborationservice.entity.Message;
import tn.esprit.autoloc.collaborationservice.event.DiscussionCreatedEvent;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;
import feign.FeignException;


@Service
@RequiredArgsConstructor
@Slf4j
public class CollaborationBusinessService {

    private final CollaborationService crudService;
    private final RabbitTemplate rabbitTemplate;
    private final ProjectClient projectClient; // Injection Feign
    private final UserClient userClient;       // Injection Feign

    // ========================================================
    // FONCTIONNALITE SYNCHRONE 1 (1 microservice : Project)
    // ========================================================
    public Discussion createDiscussionWithValidation(Discussion discussion) {
        log.info("Verification du projet via Feign : {}", discussion.getProjectId());

        try {
            ProjectDTO project = projectClient.getProjectById(discussion.getProjectId());

            if (project == null) {
                throw new RuntimeException("Le projet n'existe pas dans le Project Service.");
            }
            if ("CLOSED".equals(project.getStatus())) {
                throw new RuntimeException("Impossible de creer une discussion : le projet est cloture.");
            }

            // Sauvegarde
            Discussion savedDiscussion = crudService.createDiscussion(discussion);
            log.info("Discussion creee avec succes apres validation du projet.");

            // Evenement Asynchrone
            DiscussionCreatedEvent event = new DiscussionCreatedEvent(
                    savedDiscussion.getId(), savedDiscussion.getProjectId(), savedDiscussion.getCreatedBy());
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "discussion.created", event);

            return savedDiscussion;

        } catch (FeignException e) {
            // Feign a eu une erreur (ex: 404 Not Found)
            log.error("Erreur Feign lors de l'appel au Project Service : {}", e.getMessage());
            throw new RuntimeException("Impossible de contacter le Project Service ou le projet est introuvable.");
        }
    }
    // ========================================================
    // FONCTIONNALITE SYNCHRONE 2 (2 microservices : User + Project)
    // ========================================================
    public Message addMessageWithSyncValidation(String discussionId, Message message) {
        log.info("Verification de l'auteur et des mentions via Feign...");

        // 1. Appel Synchrone au microservice User (Verifier l'auteur)
        UserDTO author = userClient.getUserById(message.getAuthorId());

        // On vérifie juste si l'utilisateur existe (author == null)
        if (author == null) {
            throw new RuntimeException("L'auteur du message n'existe pas.");
        }

        // 2. Verifier les mentions (User + Project)
        if (message.getMentions() != null && !message.getMentions().isEmpty()) {
            Discussion discussion = crudService.findDiscussion(discussionId);
            ProjectDTO project = projectClient.getProjectById(discussion.getProjectId());

            if (project == null || "CLOSED".equals(project.getStatus())) {
                throw new RuntimeException("Le projet associe a cette discussion est cloture.");
            }

            message.getMentions().forEach(mention -> {
                UserDTO mentionedUser = userClient.getUserById(mention.getMentionedUserId());
                if (mentionedUser == null) {
                    throw new RuntimeException("Impossible de mentionner un utilisateur inexistant.");
                }
            });
        }

        // 3. Sauvegarde du message
        Message savedMessage = crudService.addMessage(discussionId, message);
        log.info("Message cree avec succes apres validation synchrone.");

        return savedMessage;
    }
}