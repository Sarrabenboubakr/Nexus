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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TaskStatusEventPublishingTests {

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
        when(projectServiceClient.getProjectById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return new ProjectSummaryDto(id.intValue(), 1, "Project " + id, null, null, "IN_PROGRESS", "HIGH");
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

    private Task buildTask(Long id, Long projectId, Task.TaskStatus status) {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", id);
        task.setProjectId(projectId);
        task.setTitle("Test Task");
        task.setStatus(status);
        return task;
    }

    @Test
    void todoToInProgress_publishesEventAfterCommit() {
        Task existing = buildTask(1L, 10L, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, 10L, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(1L, updatePayload);

        ArgumentCaptor<TaskStatusChangedEvent> eventCaptor = ArgumentCaptor.forClass(TaskStatusChangedEvent.class);
        ArgumentCaptor<MessagePostProcessor> mppCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_STATUS_CHANGED_ROUTING_KEY),
                eventCaptor.capture(),
                mppCaptor.capture()
        );

        TaskStatusChangedEvent published = eventCaptor.getValue();
        assertThat(published.taskId()).isEqualTo(1L);
        assertThat(published.projectId()).isEqualTo(10L);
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
        Task existing = buildTask(2L, 20L, Task.TaskStatus.IN_PROGRESS);
        Task updatePayload = buildTask(null, 20L, Task.TaskStatus.DONE);

        when(taskRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(2L, updatePayload);

        ArgumentCaptor<TaskStatusChangedEvent> eventCaptor = ArgumentCaptor.forClass(TaskStatusChangedEvent.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_STATUS_CHANGED_ROUTING_KEY),
                eventCaptor.capture(),
                any(MessagePostProcessor.class)
        );

        TaskStatusChangedEvent published = eventCaptor.getValue();
        assertThat(published.taskId()).isEqualTo(2L);
        assertThat(published.projectId()).isEqualTo(20L);
        assertThat(published.oldStatus()).isEqualTo("IN_PROGRESS");
        assertThat(published.newStatus()).isEqualTo("DONE");
    }

    @Test
    void doneToDone_doesNotPublishEvent() {
        Task existing = buildTask(3L, 30L, Task.TaskStatus.DONE);
        Task updatePayload = buildTask(null, 30L, Task.TaskStatus.DONE);

        when(taskRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(3L, updatePayload);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void nullStatus_preservesCurrentStatusAndDoesNotPublishEvent() {
        Task existing = buildTask(4L, 40L, Task.TaskStatus.IN_PROGRESS);
        Task updatePayload = buildTask(null, 40L, null);

        when(taskRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task result = taskService.updateTask(4L, updatePayload);

        assertThat(result.getStatus()).isEqualTo(Task.TaskStatus.IN_PROGRESS);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void saveFailure_doesNotPublishEvent() {
        Task existing = buildTask(5L, 50L, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, 50L, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenThrow(new DataIntegrityViolationException("DB failure"));

        assertThatThrownBy(() -> taskService.updateTask(5L, updatePayload))
                .isInstanceOf(DataIntegrityViolationException.class);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void transactionRollbackAfterSave_doesNotPublishEvent() {
        Task existing = buildTask(6L, 60L, Task.TaskStatus.TODO);
        Task updatePayload = buildTask(null, 60L, Task.TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(6L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            taskService.updateTask(6L, updatePayload);
            throw new IllegalStateException("Forced rollback before commit");
        })).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void messageConverter_serializesEventAsIsoJson() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        TaskStatusChangedEvent event = new TaskStatusChangedEvent(
                1L, 10L, "TODO", "IN_PROGRESS", Instant.parse("2026-12-27T20:00:00Z")
        );

        Message message = converter.toMessage(event, new MessageProperties());
        String json = new String(message.getBody(), StandardCharsets.UTF_8);

        assertThat(json)
                .contains("\"taskId\":1")
                .contains("\"projectId\":10")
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
