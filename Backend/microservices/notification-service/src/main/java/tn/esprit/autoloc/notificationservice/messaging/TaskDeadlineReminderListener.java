package tn.esprit.autoloc.notificationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.notificationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.notificationservice.dto.TaskDeadlineReminderEvent;
import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.entity.ProcessedDeadlineReminder;
import tn.esprit.autoloc.notificationservice.repository.ProcessedDeadlineReminderRepository;
import tn.esprit.autoloc.notificationservice.service.NotificationService;

import java.time.Instant;

@Component
public class TaskDeadlineReminderListener {

    private static final Logger log = LoggerFactory.getLogger(TaskDeadlineReminderListener.class);
    public static final String NOTIFICATION_TYPE = "TASK_DEADLINE_REMINDER";

    private final NotificationService notificationService;
    private final ProcessedDeadlineReminderRepository processedReminderRepository;

    public TaskDeadlineReminderListener(NotificationService notificationService,
                                        ProcessedDeadlineReminderRepository processedReminderRepository) {
        this.notificationService = notificationService;
        this.processedReminderRepository = processedReminderRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.TASK_DEADLINE_REMINDER_QUEUE)
    public void onTaskDeadlineReminder(TaskDeadlineReminderEvent event) {
        if (event == null || event.taskId() == null || event.userId() == null || event.dueDate() == null) {
            log.warn("Événement task.deadline.reminder invalide ignoré : {}", event);
            return;
        }

        String reminderKey = buildReminderKey(event.taskId(), event.userId(), event.dueDate().toString());
        if (processedReminderRepository.existsById(reminderKey)) {
            log.info("Rappel déjà traité (reminderKey={}), ignoré.", reminderKey);
            return;
        }

        try {
            processedReminderRepository.insert(new ProcessedDeadlineReminder(reminderKey, Instant.now()));
        } catch (DuplicateKeyException ex) {
            log.info("Doublon concurrent détecté (reminderKey={}), ignoré.", reminderKey);
            return;
        }

        String taskLabel = event.taskTitle() != null && !event.taskTitle().isBlank()
                ? event.taskTitle()
                : "Tâche #" + event.taskId();
        String message = String.format(
                "La tâche \"%s\" (#%d) arrive à échéance demain (%s).",
                taskLabel,
                event.taskId(),
                event.dueDate()
        );

        Notification notification = new Notification(
                String.valueOf(event.userId()),
                "Rappel de date limite",
                message,
                NOTIFICATION_TYPE
        );

        try {
            notificationService.createNotification(notification);
            log.info("Notification de rappel créée pour userId={}, taskId={}, dueDate={}",
                    event.userId(), event.taskId(), event.dueDate());
        } catch (RuntimeException ex) {
            processedReminderRepository.deleteById(reminderKey);
            throw ex;
        }
    }

    public static String buildReminderKey(Long taskId, Long userId, String dueDate) {
        return taskId + ":" + userId + ":" + dueDate;
    }
}
