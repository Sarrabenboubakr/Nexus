package tn.esprit.autoloc.taskservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.autoloc.taskservice.client.ProjectServiceClient;
import tn.esprit.autoloc.taskservice.config.RabbitMQConfig;
import tn.esprit.autoloc.taskservice.dto.ProjectSummaryDto;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.event.TaskStatusChangedEvent;
import tn.esprit.autoloc.taskservice.messaging.TaskStatusEventPublisher;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import tn.esprit.autoloc.taskservice.service.TaskService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TaskStatusEventPublishingTests {

    private static final UUID ORG_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID T1 = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private static final UUID T2 = UUID.fromString("00000000-0000-0000-0000-000000000102");
    private static final UUID T3 = UUID.fromString("00000000-0000-0000-0000-000000000103");
    private static final UUID T4 = UUID.fromString("00000000-0000-0000-0000-000000000104");
    private static final UUID T5 = UUID.fromString("00000000-0000-0000-0000-000000000105");
    private static final UUID T6 = UUID.fromString("00000000-0000-0000-0000-000000000106");
    private static final UUID P1 = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID P2 = UUID.fromString("00000000-0000-0000-0000-000000000202");
    private static final UUID P3 = UUID.fromString("00000000-0000-0000-0000-000000000203");
    private static final UUID P4 = UUID.fromString("00000000-0000-0000-0000-000000000204");
    private static final UUID P5 = UUID.fromString("00000000-0000-0000-0000-000000000205");
    private static final UUID P6 = UUID.fromString("00000000-0000-0000-0000-000000000206");

    private TaskRepository taskRepository;
    private RabbitTemplate rabbitTemplate;
    private ProjectServiceClient projectServiceClient;
    private TaskService taskService;
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(TestConfig.class);
        taskRepository = context.getBean(TaskRepository.class);
        rabbitTemplate = context.getBean(RabbitTemplate.class);
        projectServiceClient = context.getBean(ProjectServiceClient.class);
        taskService = context.getBean(TaskService.class);
        transactionTemplate = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        reset(taskRepository, rabbitTemplate, projectServiceClient);
        when(projectServiceClient.getProjectById(any(UUID.class))).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            return new ProjectSummaryDto(id, ORG_ID, "Project " + id, null, null, "IN_PROGRESS", "HIGH");
        });
    }

    @Configuration
    @EnableTransactionManagement
    static class TestConfig {

        @Bean
        TaskRepository taskRepository() {
            return mock(TaskRepository.class);
        }

        @Bean
        RabbitTemplate rabbitTemplate() {
            return mock(RabbitTemplate.class);
        }

        @Bean
        ProjectServiceClient projectServiceClient() {
            return mock(ProjectServiceClient.class);
        }

        @Bean
        PlatformTransactionManager transactionManager() {
            return new AbstractPlatformTransactionManager() {
                private final ThreadLocal<Boolean> active = ThreadLocal.withInitial(() -> false);

                @Override
                protected Object doGetTransaction() {
                    return active;
                }

                @Override
                protected boolean isExistingTransaction(Object transaction) {
                    return active.get();
                }

                @Override
                protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
                    active.set(true);
                }

                @Override
                protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
                    active.set(false);
                }

                @Override
                protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
                    active.set(false);
                }

                @Override
                protected void doCleanupAfterCompletion(Object transaction) {
                    active.set(false);
                }
            };
        }

        @Bean
        TaskService taskService(TaskRepository taskRepository,
                                ApplicationEventPublisher publisher,
                                ProjectServiceClient projectServiceClient) {
            return new TaskService(taskRepository, publisher, projectServiceClient);
        }

        @Bean
        TaskStatusEventPublisher taskStatusEventPublisher(RabbitTemplate rabbitTemplate) {
            return new TaskStatusEventPublisher(rabbitTemplate);
        }
    }

    private Task buildTask(UUID id, UUID projectId, Task.TaskStatus status) {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", id);
        task.setProjectId(projectId);
        task.setTitle("Test Task");
        task.setStatus(status);
        return task;
    }

    @Test
    void todoToInProgress_publishesEventAfterCommit() {
        Task existing = buildTask(T1, P1, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, P1, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(T1)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(T1, updatePayload);

        ArgumentCaptor<TaskStatusChangedEvent> eventCaptor = ArgumentCaptor.forClass(TaskStatusChangedEvent.class);
        ArgumentCaptor<MessagePostProcessor> mppCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_STATUS_CHANGED_ROUTING_KEY),
                eventCaptor.capture(),
                mppCaptor.capture()
        );

        TaskStatusChangedEvent published = eventCaptor.getValue();
        assertThat(published.taskId()).isEqualTo(T1);
        assertThat(published.projectId()).isEqualTo(P1);
        assertThat(published.oldStatus()).isEqualTo("TODO");
        assertThat(published.newStatus()).isEqualTo("IN_PROGRESS");
        assertThat(published.occurredAt()).isNotNull();

        MessageProperties initialProps = new MessageProperties();
        initialProps.setHeader("__TypeId__", TaskStatusChangedEvent.class.getName());
        Message message = mppCaptor.getValue().postProcessMessage(new Message(new byte[0], initialProps));
        assertThat(message.getMessageProperties().getMessageId()).isNotBlank();
        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(message.getMessageProperties().getHeaders()).doesNotContainKey("__TypeId__");
    }

    @Test
    void inProgressToDone_publishesEventAfterCommit() {
        Task existing = buildTask(T2, P2, Task.TaskStatus.IN_PROGRESS);
        Task updatePayload = buildTask(null, P2, Task.TaskStatus.DONE);

        when(taskRepository.findById(T2)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(T2, updatePayload);

        ArgumentCaptor<TaskStatusChangedEvent> eventCaptor = ArgumentCaptor.forClass(TaskStatusChangedEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_STATUS_CHANGED_ROUTING_KEY),
                eventCaptor.capture(),
                any(MessagePostProcessor.class)
        );

        TaskStatusChangedEvent published = eventCaptor.getValue();
        assertThat(published.taskId()).isEqualTo(T2);
        assertThat(published.projectId()).isEqualTo(P2);
        assertThat(published.oldStatus()).isEqualTo("IN_PROGRESS");
        assertThat(published.newStatus()).isEqualTo("DONE");
    }

    @Test
    void doneToDone_doesNotPublishEvent() {
        Task existing = buildTask(T3, P3, Task.TaskStatus.DONE);
        Task updatePayload = buildTask(null, P3, Task.TaskStatus.DONE);

        when(taskRepository.findById(T3)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(T3, updatePayload);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void nullStatus_preservesCurrentStatusAndDoesNotPublishEvent() {
        Task existing = buildTask(T4, P4, Task.TaskStatus.IN_PROGRESS);
        Task updatePayload = buildTask(null, P4, null);

        when(taskRepository.findById(T4)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.updateTask(T4, updatePayload);

        assertThat(result.getStatus()).isEqualTo(Task.TaskStatus.IN_PROGRESS);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void saveFailure_doesNotPublishEvent() {
        Task existing = buildTask(T5, P5, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, P5, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(T5)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenThrow(new DataIntegrityViolationException("DB failure"));

        assertThatThrownBy(() -> taskService.updateTask(T5, updatePayload))
                .isInstanceOf(DataIntegrityViolationException.class);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void transactionRollbackAfterSave_doesNotPublishEvent() {
        Task existing = buildTask(T6, P6, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, P6, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(T6)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            taskService.updateTask(T6, updatePayload);
            throw new IllegalStateException("Forced rollback before commit");
        })).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void messageConverter_serializesEventAsIsoJson() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(
                T1, P1, "TODO", "IN_PROGRESS", Instant.parse("2026-12-27T20:00:00Z")
        );

        Message message = converter.toMessage(event, new MessageProperties());
        String json = new String(message.getBody(), StandardCharsets.UTF_8);

        assertThat(json)
                .contains("\"taskId\":\"" + T1 + "\"")
                .contains("\"projectId\":\"" + P1 + "\"")
                .contains("\"oldStatus\":\"TODO\"")
                .contains("\"newStatus\":\"IN_PROGRESS\"")
                .contains("2026-12-27T20:00:00Z");
    }

    @Test
    void rabbitConfig_declaresDurableTopologyAndInitializesAtStartup() throws Exception {
        RabbitMQConfig config = new RabbitMQConfig();
        TopicExchange exchange = config.nexusExchange();
        Queue queue = config.taskStatusChangedQueue();
        Binding binding = config.taskStatusChangedBinding(queue, exchange);

        assertThat(exchange.getName()).isEqualTo("nexus.exchange");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(queue.getName()).isEqualTo("audit.task.status.changed.queue");
        assertThat(queue.isDurable()).isTrue();
        assertThat(binding.getExchange()).isEqualTo("nexus.exchange");
        assertThat(binding.getDestination()).isEqualTo("audit.task.status.changed.queue");
        assertThat(binding.getRoutingKey()).isEqualTo("task.status.changed");

        AmqpAdmin amqpAdmin = mock(AmqpAdmin.class);
        config.initializeRabbitTopology(amqpAdmin).run(null);
        verify(amqpAdmin, times(1)).initialize();
    }
}
