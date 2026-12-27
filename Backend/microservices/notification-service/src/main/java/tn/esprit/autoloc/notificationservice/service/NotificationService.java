
package tn.esprit.autoloc.notificationservice.service;

import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.event.ProjectCompletedEvent;
import tn.esprit.autoloc.notificationservice.repository.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // CREATE
    public Notification createNotification(Notification notification) {
        notification.setId(null);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        return notificationRepository.save(notification);
    }

    // READ ALL
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    // READ BY ID
    public Notification getNotificationById(String id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification introuvable : " + id
                ));
    }

    // READ BY USER
    public List<Notification> getNotificationsByUser(String userId) {
        return notificationRepository.findByUserId(userId);
    }

    // READ UNREAD BY USER
    public List<Notification> getUnreadNotificationsByUser(String userId) {
        return notificationRepository.findByUserIdAndIsReadFalse(userId);
    }

    // READ BY PROJECT
    public List<Notification> getNotificationsByProject(Integer projectId) {
        return notificationRepository.findByProjectId(projectId);
    }

    // UPDATE
    public Notification updateNotification(String id, Notification updatedNotification) {
        Notification existing = getNotificationById(id);

        existing.setUserId(updatedNotification.getUserId());
        existing.setTitle(updatedNotification.getTitle());
        existing.setMessage(updatedNotification.getMessage());
        existing.setType(updatedNotification.getType());

        return notificationRepository.save(existing);
    }

    // MARK AS READ
    public Notification markAsRead(String id) {
        Notification notification = getNotificationById(id);
        notification.setRead(true);

        return notificationRepository.save(notification);
    }

    // CREATE FROM PROJECT COMPLETED EVENT
    public List<Notification> notifyProjectCompleted(ProjectCompletedEvent event) {
        Set<String> recipients = new LinkedHashSet<>();
        if (event.getRecipientUserIds() != null) {
            for (String userId : event.getRecipientUserIds()) {
                if (userId != null && !userId.isBlank()) {
                    recipients.add(userId.trim());
                }
            }
        }
        if (recipients.isEmpty() && event.getCreatedBy() != null) {
            recipients.add(String.valueOf(event.getCreatedBy()));
        }
        if (recipients.isEmpty()) {
            recipients.add("system");
        }

        String projectName = (event.getProjectName() != null && !event.getProjectName().isBlank())
                ? event.getProjectName()
                : "Projet #" + event.getProjectId();
        String status = (event.getStatus() != null && !event.getStatus().isBlank())
                ? event.getStatus()
                : "COMPLETED";
        LocalDateTime createdAt = event.getCompletedAt() != null ? event.getCompletedAt() : LocalDateTime.now();

        List<Notification> savedNotifications = new ArrayList<>();
        for (String userId : recipients) {
            if (event.getEventId() != null
                    && notificationRepository.existsByEventIdAndUserId(event.getEventId(), userId)) {
                continue;
            }
            Notification notification = new Notification(
                    userId,
                    "Projet terminé : " + projectName,
                    "Le projet \"" + projectName + "\" est passé au statut " + status + ".",
                    "PROJECT_COMPLETED"
            );
            notification.setProjectId(event.getProjectId());
            notification.setEventId(event.getEventId());
            notification.setCreatedAt(createdAt);
            savedNotifications.add(notificationRepository.save(notification));
        }
        return savedNotifications;
    }

    // DELETE
    public void deleteNotification(String id) {
        Notification notification = getNotificationById(id);
        notificationRepository.delete(notification);
    }
}
