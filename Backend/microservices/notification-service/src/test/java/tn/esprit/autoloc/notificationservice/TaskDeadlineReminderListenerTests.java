package tn.esprit.autoloc.notificationservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.SmartMessageConverter;
import org.springframework.dao.DuplicateKeyException;
import tn.esprit.autoloc.notificationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.notificationservice.dto.TaskDeadlineReminderEvent;
import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.entity.ProcessedDeadlineReminder;
import tn.esprit.autoloc.notificationservice.messaging.TaskDeadlineReminderListener;
import tn.esprit.autoloc.notificationservice.repository.ProcessedDeadlineReminderRepository;
import tn.esprit.autoloc.notificationservice.service.NotificationService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class TaskDeadlineReminderListenerTests {

    private NotificationService notificationService;
    private ProcessedDeadlineReminderRepository processedReminderRepository;
    private TaskDeadlineReminderListener listener;
    private Set<String> processedKeys;
    private List<Notification> savedNotifications;

    @BeforeEach
    void setUp() {
        processedKeys = new HashSet<>();
        savedNotifications = new ArrayList<>();

        notificationService = mock(NotificationService.class);
        processedReminderRepository = mock(ProcessedDeadlineReminderRepository.class);

        when(processedReminderRepository.existsById(anyString()))
                .thenAnswer(inv -> processedKeys.contains(inv.getArgument(0)));
        when(processedReminderRepository.insert(any(ProcessedDeadlineReminder.class)))
                .thenAnswer(inv -> {
                    ProcessedDeadlineReminder reminder = inv.getArgument(0);
                    if (!processedKeys.add(reminder.getId())) {
                        throw new DuplicateKeyException("Duplicate reminder: " + reminder.getId());
                    }
                    return reminder;
                });
        when(notificationService.createNotification(any(Notification.class)))
                .thenAnswer(inv -> {
                    Notification notification = inv.getArgument(0);
                    savedNotifications.add(notification);
                    return notification;
                });

        listener = new TaskDeadlineReminderListener(notificationService, processedReminderRepository);
    }

    @Test
    void reminderEvent_createsNotificationForAssignedUser() {
        TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(
                1L, 10L, 42L, "Finaliser API", LocalDate.of(2026, 12, 28)
        );

        listener.onTaskDeadlineReminder(event);

        assertThat(savedNotifications).hasSize(1);
        Notification notification = savedNotifications.get(0);
        assertThat(notification.getUserId()).isEqualTo("42");
        assertThat(notification.getType()).isEqualTo("TASK_DEADLINE_REMINDER");
        assertThat(notification.getTitle()).isEqualTo("Rappel de date limite");
        assertThat(notification.getMessage())
                .contains("Finaliser API")
                .contains("2026-12-28");
        assertThat(notification.isRead()).isFalse();
    }

    @Test
    void duplicateReminder_doesNotCreateSecondNotification() {
        TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(
                1L, 10L, 42L, "Finaliser API", LocalDate.of(2026, 12, 28)
        );

        listener.onTaskDeadlineReminder(event);
        listener.onTaskDeadlineReminder(event);

        assertThat(savedNotifications).hasSize(1);
        verify(notificationService, times(1)).createNotification(any(Notification.class));
    }

    @Test
    void concurrentDuplicateInsert_isIgnoredGracefully() {
        TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(
                2L, 20L, 50L, "Tests", LocalDate.of(2026, 12, 28)
        );
        when(processedReminderRepository.existsById(anyString())).thenReturn(false);
        when(processedReminderRepository.insert(any(ProcessedDeadlineReminder.class)))
                .thenThrow(new DuplicateKeyException("Concurrent duplicate"));

        assertThatCode(() -> listener.onTaskDeadlineReminder(event)).doesNotThrowAnyException();
        verify(notificationService, never()).createNotification(any(Notification.class));
    }

    @Test
    void messageConverter_deserializesJsonWithoutTypeIdIntoLocalDto() {
        RabbitMQConfig config = new RabbitMQConfig();
        SmartMessageConverter converter = (SmartMessageConverter) config.messageConverter();

        String json = """
                {"taskId":1,"projectId":10,"userId":42,"taskTitle":"Finaliser API","dueDate":"2026-12-28"}
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setInferredArgumentType(TaskDeadlineReminderEvent.class);
        Message message = new Message(json.getBytes(StandardCharsets.UTF_8), props);

        Object converted = converter.fromMessage(message, TaskDeadlineReminderEvent.class);

        assertThat(converted).isInstanceOf(TaskDeadlineReminderEvent.class);
        TaskDeadlineReminderEvent dto = (TaskDeadlineReminderEvent) converted;
        assertThat(dto.taskId()).isEqualTo(1L);
        assertThat(dto.projectId()).isEqualTo(10L);
        assertThat(dto.userId()).isEqualTo(42L);
        assertThat(dto.taskTitle()).isEqualTo("Finaliser API");
        assertThat(dto.dueDate()).isEqualTo(LocalDate.of(2026, 12, 28));
    }
}
