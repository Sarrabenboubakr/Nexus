package tn.esprit.autoloc.taskservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.taskservice.config.RabbitMQConfig;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskAssignment;
import tn.esprit.autoloc.taskservice.event.TaskDeadlineReminderEvent;
import tn.esprit.autoloc.taskservice.repository.TaskAssignmentRepository;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TaskDeadlineReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(TaskDeadlineReminderScheduler.class);

    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final RabbitTemplate rabbitTemplate;
    private final Clock clock;
    private final Set<String> sentReminderKeys = ConcurrentHashMap.newKeySet();

    @Autowired
    public TaskDeadlineReminderScheduler(TaskRepository taskRepository,
                                         TaskAssignmentRepository taskAssignmentRepository,
                                         RabbitTemplate rabbitTemplate) {
        this(taskRepository, taskAssignmentRepository, rabbitTemplate, Clock.systemDefaultZone());
    }

    public TaskDeadlineReminderScheduler(TaskRepository taskRepository,
                                         TaskAssignmentRepository taskAssignmentRepository,
                                         RabbitTemplate rabbitTemplate,
                                         Clock clock) {
        this.taskRepository = taskRepository;
        this.taskAssignmentRepository = taskAssignmentRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.clock = clock;
    }

    @Scheduled(cron = "${task.deadline-reminder.cron:0 0 8 * * *}")
    public int sendTomorrowDeadlineReminders() {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        List<Task> tasksDueTomorrow = taskRepository.findByDueDateAndStatusNot(tomorrow, Task.TaskStatus.DONE);
        int publishedCount = 0;

        for (Task task : tasksDueTomorrow) {
            if (task.getDueDate() == null
                    || !task.getDueDate().equals(tomorrow)
                    || task.getStatus() == Task.TaskStatus.DONE) {
                continue;
            }

            List<TaskAssignment> assignments = taskAssignmentRepository
                    .findByTaskIdAndStatusNot(task.getId(), TaskAssignment.AssignmentStatus.REJECTED);

            for (TaskAssignment assignment : assignments) {
                if (assignment.getUserId() == null
                        || assignment.getStatus() == TaskAssignment.AssignmentStatus.REJECTED) {
                    continue;
                }

                String reminderKey = buildReminderKey(task.getId(), assignment.getUserId(), task.getDueDate());
                if (sentReminderKeys.contains(reminderKey)) {
                    log.debug("Rappel déjà publié pour {}, ignoré.", reminderKey);
                    continue;
                }

                TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(
                        task.getId(),
                        task.getProjectId(),
                        assignment.getUserId(),
                        task.getTitle(),
                        task.getDueDate()
                );

                try {
                    rabbitTemplate.convertAndSend(
                            RabbitMQConfig.EXCHANGE_NAME,
                            RabbitMQConfig.TASK_DEADLINE_REMINDER_ROUTING_KEY,
                            event,
                            message -> {
                                message.getMessageProperties().setMessageId(reminderKey);
                                message.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                                message.getMessageProperties().getHeaders().remove("__TypeId__");
                                return message;
                            }
                    );
                    sentReminderKeys.add(reminderKey);
                    publishedCount++;
                    log.info("Rappel de date limite publié : taskId={}, userId={}, dueDate={}",
                            task.getId(), assignment.getUserId(), task.getDueDate());
                } catch (AmqpException ex) {
                    log.error("Échec de publication du rappel RabbitMQ : taskId={}, userId={}, dueDate={}",
                            task.getId(), assignment.getUserId(), task.getDueDate(), ex);
                }
            }
        }

        return publishedCount;
    }

    public static String buildReminderKey(UUID taskId, String userId, LocalDate dueDate) {
        return taskId + ":" + userId + ":" + dueDate;
    }
}