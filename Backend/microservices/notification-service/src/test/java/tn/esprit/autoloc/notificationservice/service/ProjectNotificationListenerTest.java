package tn.esprit.autoloc.notificationservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import tn.esprit.autoloc.notificationservice.config.RabbitMQConfig;
import tn.esprit.autoloc.notificationservice.entity.Notification;
import tn.esprit.autoloc.notificationservice.event.ProjectCompletedEvent;
import tn.esprit.autoloc.notificationservice.event.ProjectEventListener;
import tn.esprit.autoloc.notificationservice.repository.NotificationRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectNotificationListenerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void handleProjectCompleted_createsNotificationsForRecipients() {
        LocalDateTime completedAt = LocalDateTime.of(2026, 12, 10, 18, 50);
        ProjectCompletedEvent event = new ProjectCompletedEvent(
                "evt-100",
                42,
                "Nexus Portal",
                UUID.randomUUID(),
                "IN_PROGRESS",
                "COMPLETED",
                5,
                List.of("5", "12"),
                completedAt
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-100", "5")).thenReturn(false);
        when(notificationRepository.existsByEventIdAndUserId("evt-100", "12")).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectEventListener listener = new ProjectEventListener(notificationService);
        listener.handleProjectCompleted(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(2)).save(captor.capture());

        List<Notification> saved = captor.getAllValues();
        assertThat(saved).extracting(Notification::getUserId).containsExactly("5", "12");
        assertThat(saved.get(0).getTitle()).isEqualTo("Projet terminé : Nexus Portal");
        assertThat(saved.get(0).getMessage()).contains("Nexus Portal").contains("COMPLETED");
        assertThat(saved.get(0).getType()).isEqualTo("PROJECT_COMPLETED");
        assertThat(saved.get(0).getProjectId()).isEqualTo(42);
        assertThat(saved.get(0).getEventId()).isEqualTo("evt-100");
        assertThat(saved.get(0).isRead()).isFalse();
    }

    @Test
    void notifyProjectCompleted_isIdempotentAndFallsBackToSystem() {
        when(notificationRepository.existsByEventIdAndUserId("evt-dup", "system")).thenReturn(true);
        ProjectCompletedEvent dupEvent = new ProjectCompletedEvent(
                "evt-dup", 1, "Projet Dup", UUID.randomUUID(), "IN_PROGRESS", "DONE", null, null, null
        );

        List<Notification> result = notificationService.notifyProjectCompleted(dupEvent);
        assertThat(result).isEmpty();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void messageConverter_deserializesProducerEventAcrossPackages() {
        RabbitMQConfig config = new RabbitMQConfig();
        MessageConverter converter = config.messageConverter();
        assertThat(converter).isInstanceOf(JacksonJsonMessageConverter.class);

        String json = """
                {
                  "eventId": "evt-777",
                  "projectId": 77,
                  "projectName": "Projet Terminé",
                  "organizationId": "11111111-1111-1111-1111-111111111111",
                  "previousStatus": "IN_PROGRESS",
                  "status": "COMPLETED",
                  "createdBy": 5,
                  "recipientUserIds": ["5", "9"],
                  "completedAt": "2026-12-10T18:55:00"
                }
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "tn.esprit.autoloc.projectservice.event.ProjectCompletedEvent");
        props.setInferredArgumentType(ProjectCompletedEvent.class);

        Message msg = new Message(json.getBytes(StandardCharsets.UTF_8), props);
        Object converted = converter.fromMessage(msg);

        assertThat(converted).isInstanceOf(ProjectCompletedEvent.class);
        ProjectCompletedEvent event = (ProjectCompletedEvent) converted;
        assertThat(event.getProjectId()).isEqualTo(77);
        assertThat(event.getStatus()).isEqualTo("COMPLETED");
        assertThat(event.getRecipientUserIds()).containsExactly("5", "9");
    }
}
