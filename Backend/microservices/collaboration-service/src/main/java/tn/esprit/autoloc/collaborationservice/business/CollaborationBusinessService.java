package tn.esprit.autoloc.collaborationservice.business;

import feign.FeignException;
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
import tn.esprit.autoloc.collaborationservice.event.MentionEvent;
import tn.esprit.autoloc.collaborationservice.service.CollaborationService;

@Service
@RequiredArgsConstructor
@Slf4j
public class CollaborationBusinessService {

    private final CollaborationService crudService;
    private final RabbitTemplate rabbitTemplate;
    private final ProjectClient projectClient;
    private final UserClient userClient;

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

            // Evenement Asynchrone 1
            DiscussionCreatedEvent event = new DiscussionCreatedEvent(
                    savedDiscussion.getId(), savedDiscussion.getProjectId(), savedDiscussion.getCreatedBy());
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "discussion.created", event);
            log.info("Evenement publie : discussion.created pour l'ID {}", savedDiscussion.getId());

            return savedDiscussion;

        } catch (FeignException e) {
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

        // Evenement Asynchrone 2 (Mentions) -> consomme par notification-service
        if (savedMessage.getMentions() != null && !savedMessage.getMentions().isEmpty()) {
            savedMessage.getMentions().forEach(mention -> {
                rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, "message.mentioned",
                        new MentionEvent(savedMessage.getId(), discussionId,
                                savedMessage.getAuthorId(), mention.getMentionedUserId()));
                log.info("Evenement publie : message.mentioned pour l'utilisateur {}", mention.getMentionedUserId());
            });
        }

        return savedMessage;
    }

    // ========================================================
    // FONCTIONNALITE SYNCHRONE 3 (1 microservice : User)
    // ========================================================
    public String getMessageAuthorName(String messageId) {
        log.info("Recuperation du nom de l'auteur pour le message : {}", messageId);

        Message message = crudService.findMessage(messageId);
        if (message == null) {
            throw new RuntimeException("Message introuvable");
        }

        UserDTO author = userClient.getUserById(message.getAuthorId());
        if (author == null) {
            return "Auteur inconnu";
        }

        return author.getFirstName() + " " + author.getLastName();
    }

    // ========================================================
    // FONCTIONNALITE SYNCHRONE 4 (2 microservices : User + Project)
    // ========================================================
    public Discussion closeDiscussionWithSyncValidation(String discussionId, String userId) {
        log.info("Demande de cloture de la discussion {} par l'utilisateur {}", discussionId, userId);

        UserDTO user = userClient.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("L'utilisateur demandeur n'existe pas.");
        }

        Discussion discussion = crudService.findDiscussion(discussionId);

        if (discussion.getProjectId() == null || discussion.getProjectId().isEmpty()) {
            throw new RuntimeException("Impossible de cloturer : cette discussion n'est liee a aucun projet.");
        }

        ProjectDTO project = projectClient.getProjectById(discussion.getProjectId());
        if (project == null || "CLOSED".equals(project.getStatus())) {
            throw new RuntimeException("Impossible de cloturer la discussion car le projet est deja termine.");
        }

        discussion.setClosed(true);
        Discussion updatedDiscussion = crudService.updateDiscussion(discussionId, discussion);
        log.info("Discussion {} cloturee avec succes.", discussionId);

        return updatedDiscussion;
    }
}