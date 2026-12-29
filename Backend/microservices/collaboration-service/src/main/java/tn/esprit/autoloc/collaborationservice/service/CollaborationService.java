package tn.esprit.autoloc.collaborationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.collaborationservice.entity.Discussion;
import tn.esprit.autoloc.collaborationservice.entity.Mention;
import tn.esprit.autoloc.collaborationservice.entity.Message;
import tn.esprit.autoloc.collaborationservice.repository.DiscussionRepository;
import tn.esprit.autoloc.collaborationservice.repository.MessageRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollaborationService {

    private final DiscussionRepository discussionRepository;
    private final MessageRepository messageRepository;

    // ===================== Discussions =====================

    public Discussion createDiscussion(Discussion discussion) {
        discussion.setId(null);
        discussion.setCreatedAt(LocalDateTime.now());
        discussion.setClosed(false);
        return discussionRepository.save(discussion);
    }

    public Discussion initializeProjectDiscussion(String projectId, String performedBy) {
        return discussionRepository.findByProjectId(projectId)
                .orElseGet(() -> {
                    Discussion discussion = new Discussion();
                    discussion.setProjectId(projectId);
                    discussion.setTitre("Espace de discussion - Projet #" + projectId);
                    discussion.setDescription("Espace de collaboration créé automatiquement pour le projet " + projectId);
                    discussion.setCreatedBy(performedBy != null && !performedBy.isBlank() ? performedBy : "system");
                    discussion.setCreatedAt(LocalDateTime.now());
                    discussion.setClosed(false);
                    Discussion saved = discussionRepository.save(discussion);
                    log.info("Espace de discussion créé automatiquement [discussionId={}, projectId={}]",
                            saved.getId(), projectId);
                    return saved;
                });
    }

    public Discussion findDiscussionByProjectId(String projectId) {
        return discussionRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Discussion introuvable pour le projet : " + projectId));
    }

    public List<Discussion> findAllDiscussions() {
        return discussionRepository.findAll();
    }

    public Discussion findDiscussion(String id) {
        return discussionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Discussion introuvable : " + id));
    }

    public Discussion updateDiscussion(String id, Discussion input) {
        Discussion existing = findDiscussion(id);
        existing.setTitre(input.getTitre());
        existing.setDescription(input.getDescription());
        if (input.getClosed() != null) {
            existing.setClosed(input.getClosed());
        }
        return discussionRepository.save(existing);
    }

    public void deleteDiscussion(String id) {
        findDiscussion(id);
        messageRepository.deleteByDiscussionId(id);
        discussionRepository.deleteById(id);
    }

    // ===================== Messages =====================

    public Message addMessage(String discussionId, Message message) {
        Discussion discussion = findDiscussion(discussionId);
        if (Boolean.TRUE.equals(discussion.getClosed())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La discussion est fermée");
        }
        message.setId(null);
        message.setDiscussionId(discussionId);
        message.setSentAt(LocalDateTime.now());
        if (message.getMentions() != null) {
            for (Mention mention : message.getMentions()) {
                mention.setMentionedAt(LocalDateTime.now());
            }
        }
        return messageRepository.save(message);
    }

    public List<Message> findMessages(String discussionId) {
        findDiscussion(discussionId);
        return messageRepository.findByDiscussionIdOrderBySentAtAsc(discussionId);
    }

    public Message findMessage(String messageId) {
        return messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Message introuvable : " + messageId));
    }

    public Message updateMessage(String messageId, Message input) {
        Message existing = findMessage(messageId);
        existing.setContent(input.getContent());
        if (input.getMentions() != null) {
            input.getMentions().forEach(m -> m.setMentionedAt(LocalDateTime.now()));
            existing.setMentions(input.getMentions());
        }
        return messageRepository.save(existing);
    }

    public void deleteMessage(String messageId) {
        findMessage(messageId);
        messageRepository.deleteById(messageId);
    }

    // ===================== Mentions =====================

    public List<Message> findMessagesMentioning(String userId) {
        return messageRepository.findByMentionsMentionedUserId(userId);
    }
}