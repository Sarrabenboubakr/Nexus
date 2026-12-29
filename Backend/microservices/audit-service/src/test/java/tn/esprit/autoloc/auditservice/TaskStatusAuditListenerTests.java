package tn.esprit.autoloc.auditservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.SmartMessageConverter;
import org.springframework.dao.DataIntegrityViolationException;
import tn.esprit.autoloc.auditservice.config.RabbitMQConfig;
import tn.esprit.autoloc.auditservice.dto.TaskStatusChangedEvent;
import tn.esprit.autoloc.auditservice.entities.AuditEvent;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.messaging.TaskStatusAuditListener;
import tn.esprit.autoloc.auditservice.repositories.AuditEventRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;
import tn.esprit.autoloc.auditservice.services.TaskStatusAuditService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class TaskStatusAuditListenerTests {

    private Map<String, AuditEvent> eventsStore;
    private Map<String, AuditLog> logsByEventIdStore;
    private AuditEventRepository auditEventRepository;
    private AuditLogRepository auditLogRepository;
    private TaskStatusAuditService auditService;
    private TaskStatusAuditListener listener;

    @BeforeEach
    void setUp() {
        eventsStore = new LinkedHashMap<>();
        logsByEventIdStore = new LinkedHashMap<>();

        auditEventRepository = mock(AuditEventRepository.class);
        auditLogRepository = mock(AuditLogRepository.class);

        when(auditEventRepository.existsById(anyString()))
                .thenAnswer(inv -> eventsStore.containsKey(inv.getArgument(0)));
        when(auditEventRepository.saveAndFlush(any(AuditEvent.class)))
                .thenAnswer(inv -> {
                    AuditEvent event = inv.getArgument(0);
                    eventsStore.put(event.getId(), event);
                    return event;
                });

        when(auditLogRepository.existsByEventId(anyString()))
                .thenAnswer(inv -> logsByEventIdStore.containsKey(inv.getArgument(0)));
        when(auditLogRepository.saveAndFlush(any(AuditLog.class)))
                .thenAnswer(inv -> {
                    AuditLog log = inv.getArgument(0);
                    logsByEventIdStore.put(log.getEventId(), log);
                    return log;
                });

        auditService = new TaskStatusAuditService(auditEventRepository, auditLogRepository);
        listener = new TaskStatusAuditListener(auditService);
    }

    @Test
    void todoToInProgress_recordsAuditEventAndAuditLog() {
        Instant occurredAt = Instant.parse("2026-12-27T20:00:00Z");
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(1L, 10L, "TODO", "IN_PROGRESS", occurredAt);

        listener.onTaskStatusChanged(event, "msg-001");

        assertThat(eventsStore).hasSize(1);
        assertThat(logsByEventIdStore).hasSize(1);

        AuditEvent savedEvent = eventsStore.get("msg-001");
        assertThat(savedEvent.getEventType()).isEqualTo("TASK_STATUS_CHANGED");
        assertThat(savedEvent.getSourceService()).isEqualTo("task-service");
        assertThat(savedEvent.getEntityType()).isEqualTo("TASK");
        assertThat(savedEvent.getEntityId()).isEqualTo("1");
        assertThat(savedEvent.getOccurredAt()).isEqualTo(occurredAt);
        assertThat(savedEvent.getEventData())
                .contains("\"taskId\":1")
                .contains("\"projectId\":10")
                .contains("\"oldStatus\":\"TODO\"")
                .contains("\"newStatus\":\"IN_PROGRESS\"");

        AuditLog savedLog = logsByEventIdStore.get("msg-001");
        assertThat(savedLog.getEventId()).isEqualTo("msg-001");
        assertThat(savedLog.getAction()).isEqualTo("TASK_STATUS_CHANGED");
        assertThat(savedLog.getEntityType()).isEqualTo("TASK");
        assertThat(savedLog.getEntityId()).isEqualTo("1");
        assertThat(savedLog.getDescription()).contains("TODO").contains("IN_PROGRESS").contains("projectId=10");
    }

    @Test
    void inProgressToDone_recordsAuditEventAndAuditLog() {
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(
                2L, 20L, "IN_PROGRESS", "DONE", Instant.parse("2026-12-27T20:05:00Z")
        );

        listener.onTaskStatusChanged(event, "msg-002");

        assertThat(eventsStore).hasSize(1);
        assertThat(logsByEventIdStore).hasSize(1);
        assertThat(logsByEventIdStore.get("msg-002").getDescription())
                .contains("IN_PROGRESS")
                .contains("DONE");
    }

    @Test
    void duplicateMessageWithSameMessageId_isIgnored() {
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(
                3L, 30L, "TODO", "IN_PROGRESS", Instant.parse("2026-12-27T20:10:00Z")
        );

        listener.onTaskStatusChanged(event, "msg-dup-1");
        listener.onTaskStatusChanged(event, "msg-dup-1");
        listener.onTaskStatusChanged(event, "msg-dup-1");

        assertThat(eventsStore).hasSize(1);
        assertThat(logsByEventIdStore).hasSize(1);
        verify(auditEventRepository, times(1)).saveAndFlush(any(AuditEvent.class));
        verify(auditLogRepository, times(1)).saveAndFlush(any(AuditLog.class));
    }

    @Test
    void duplicateMessageWithoutMessageId_isDeduplicatedByPayloadHash() {
        Instant occurredAt = Instant.parse("2026-12-27T20:15:00Z");
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(4L, 40L, "TODO", "IN_PROGRESS", occurredAt);

        listener.onTaskStatusChanged(event, null);
        listener.onTaskStatusChanged(event, null);

        assertThat(eventsStore).hasSize(1);
        assertThat(logsByEventIdStore).hasSize(1);
        verify(auditEventRepository, times(1)).saveAndFlush(any(AuditEvent.class));
        verify(auditLogRepository, times(1)).saveAndFlush(any(AuditLog.class));
    }

    @Test
    void concurrentDuplicateException_isHandledGracefully() {
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(
                5L, 50L, "TODO", "IN_PROGRESS", Instant.parse("2026-12-27T20:20:00Z")
        );
        when(auditEventRepository.saveAndFlush(any(AuditEvent.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate primary key"));

        assertThatCode(() -> listener.onTaskStatusChanged(event, "msg-race"))
                .doesNotThrowAnyException();
    }

    @Test
    void messageConverter_deserializesCrossPackageProducerTypeIdIntoLocalDto() {
        RabbitMQConfig config = new RabbitMQConfig();
        SmartMessageConverter converter = (SmartMessageConverter) config.messageConverter();
        assertThat(converter).isInstanceOf(JacksonJsonMessageConverter.class);

        String payload = """
                {"taskId":7,"projectId":77,"oldStatus":"TODO","newStatus":"IN_PROGRESS","occurredAt":"2026-12-27T20:30:00Z"}
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "tn.esprit.autoloc.taskservice.event.TaskStatusChangedEvent");
        props.setInferredArgumentType(TaskStatusChangedEvent.class);
        Message message = new Message(payload.getBytes(StandardCharsets.UTF_8), props);

        Object converted = converter.fromMessage(message, TaskStatusChangedEvent.class);

        assertThat(converted).isInstanceOf(TaskStatusChangedEvent.class);
        TaskStatusChangedEvent dto = (TaskStatusChangedEvent) converted;
        assertThat(dto.taskId()).isEqualTo(7L);
        assertThat(dto.projectId()).isEqualTo(77L);
        assertThat(dto.oldStatus()).isEqualTo("TODO");
        assertThat(dto.newStatus()).isEqualTo("IN_PROGRESS");
        assertThat(dto.occurredAt()).isEqualTo(Instant.parse("2026-12-27T20:30:00Z"));
    }

    @Test
    void messageConverter_deserializesJsonWithoutTypeIdHeader() {
        RabbitMQConfig config = new RabbitMQConfig();
        SmartMessageConverter converter = (SmartMessageConverter) config.messageConverter();

        String payload = """
                {"taskId":8,"projectId":88,"oldStatus":"IN_PROGRESS","newStatus":"DONE","occurredAt":"2026-12-27T20:35:00Z"}
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setInferredArgumentType(TaskStatusChangedEvent.class);
        Message message = new Message(payload.getBytes(StandardCharsets.UTF_8), props);

        Object converted = converter.fromMessage(message, TaskStatusChangedEvent.class);

        assertThat(converted).isInstanceOf(TaskStatusChangedEvent.class);
        TaskStatusChangedEvent dto = (TaskStatusChangedEvent) converted;
        assertThat(dto.taskId()).isEqualTo(8L);
        assertThat(dto.projectId()).isEqualTo(88L);
        assertThat(dto.oldStatus()).isEqualTo("IN_PROGRESS");
        assertThat(dto.newStatus()).isEqualTo("DONE");
        assertThat(dto.occurredAt()).isEqualTo(Instant.parse("2026-12-27T20:35:00Z"));
    }
}
