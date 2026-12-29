package tn.esprit.autoloc.taskservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.autoloc.taskservice.config.RabbitMQConfig;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskAssignment;
import tn.esprit.autoloc.taskservice.event.TaskDeadlineReminderEvent;
import tn.esprit.autoloc.taskservice.messaging.TaskDeadlineReminderScheduler;
import tn.esprit.autoloc.taskservice.repository.TaskAssignmentRepository;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TaskDeadlineReminderSchedulerTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 28);
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final UUID TASK_1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID TASK_2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID TASK_3 = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID TASK_4 = UUID.fromString("00000000-0000-0000-0000-000000000004");
    private static final UUID TASK_5 = UUID.fromString("00000000-0000-0000-0000-000000000005");
    private static final UUID ASSIGNED_BY = UUID.fromString("00000000-0000-0000-0000-000000000099");

    private TaskRepository taskRepository;
    private TaskAssignmentRepository taskAssignmentRepository;
    private RabbitTemplate rabbitTemplate;
    private TaskDeadlineReminderScheduler scheduler;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
        taskAssignmentRepository = mock(TaskAssignmentRepository.class);
        rabbitTemplate = mock(RabbitTemplate.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-27T08:00:00Z"), ZoneOffset.UTC);
        scheduler = new TaskDeadlineReminderScheduler(taskRepository, taskAssignmentRepository, rabbitTemplate, fixedClock);
    }

    private Task buildTask(UUID id, UUID projectId, String title, Task.TaskStatus status, LocalDate dueDate) {
        Task task = new Task();
        ReflectionTestUtils.setField(task, "id", id);
        task.setProjectId(projectId);
        task.setTitle(title);
        task.setStatus(status);
        task.setDueDate(dueDate);
        return task;
    }

    private TaskAssignment buildAssignment(Task task, String userId, TaskAssignment.AssignmentStatus status) {
        TaskAssignment assignment = new TaskAssignment();
        assignment.setTask(task);
        assignment.setUserId(userId);
        assignment.setAssignedBy(ASSIGNED_BY);
        assignment.setStatus(status);
        return assignment;
    }

    @Test
    void taskDueTomorrow_publishesPersistentReminderForNonRejectedAssignees() {
        Task task = buildTask(TASK_1, PROJECT_ID, "Finaliser API", Task.TaskStatus.IN_PROGRESS, TOMORROW);
        TaskAssignment accepted = buildAssignment(task, "42", TaskAssignment.AssignmentStatus.ACCEPTED);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(TASK_1, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(accepted));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isEqualTo(1);
        ArgumentCaptor<TaskDeadlineReminderEvent> eventCaptor = ArgumentCaptor.forClass(TaskDeadlineReminderEvent.class);
        ArgumentCaptor<MessagePostProcessor> mppCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_DEADLINE_REMINDER_ROUTING_KEY),
                eventCaptor.capture(),
                mppCaptor.capture()
        );

        TaskDeadlineReminderEvent event = eventCaptor.getValue();
        assertThat(event.taskId()).isEqualTo(TASK_1);
        assertThat(event.projectId()).isEqualTo(PROJECT_ID);
        assertThat(event.userId()).isEqualTo("42");
        assertThat(event.taskTitle()).isEqualTo("Finaliser API");
        assertThat(event.dueDate()).isEqualTo(TOMORROW);

        MessageProperties props = new MessageProperties();
        props.setHeader("__TypeId__", TaskDeadlineReminderEvent.class.getName());
        Message message = mppCaptor.getValue().postProcessMessage(new Message(new byte[0], props));
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo(TASK_1 + ":42:2026-12-28");
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(message.getMessageProperties().getHeaders()).doesNotContainKey("__TypeId__");
    }

    @Test
    void taskDueInThreeDays_publishesNothing() {
        Task taskIn3Days = buildTask(TASK_2, PROJECT_ID, "Plus tard", Task.TaskStatus.TODO, TODAY.plusDays(3));
        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(taskIn3Days));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void doneTaskDueTomorrow_publishesNothing() {
        Task doneTask = buildTask(TASK_3, PROJECT_ID, "Déjà finie", Task.TaskStatus.DONE, TOMORROW);
        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(doneTask));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void rejectedAssignment_isIgnored() {
        Task task = buildTask(TASK_4, PROJECT_ID, "Tâche", Task.TaskStatus.TODO, TOMORROW);
        TaskAssignment rejected = buildAssignment(task, "55", TaskAssignment.AssignmentStatus.REJECTED);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(TASK_4, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(rejected));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void runningSchedulerTwiceSameDay_doesNotPublishDuplicate() {
        Task task = buildTask(TASK_5, PROJECT_ID, "Tâche urgente", Task.TaskStatus.TODO, TOMORROW);
        TaskAssignment pending = buildAssignment(task, "77", TaskAssignment.AssignmentStatus.PENDING);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(TASK_5, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(pending));

        int firstRun = scheduler.sendTomorrowDeadlineReminders();
        int secondRun = scheduler.sendTomorrowDeadlineReminders();

        assertThat(firstRun).isEqualTo(1);
        assertThat(secondRun).isZero();
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_NAME),
                eq(RabbitMQConfig.TASK_DEADLINE_REMINDER_ROUTING_KEY),
                any(TaskDeadlineReminderEvent.class),
                any(MessagePostProcessor.class)
        );
    }

    @Test
    void messageConverter_serializesLocalDateAsIsoJson() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(TASK_1, PROJECT_ID, "42", "Finaliser API", TOMORROW);

        Message message = converter.toMessage(event, new MessageProperties());
        String json = new String(message.getBody(), StandardCharsets.UTF_8);

        assertThat(json)
                .contains("\"taskId\":\"" + TASK_1 + "\"")
                .contains("\"projectId\":\"" + PROJECT_ID + "\"")
                .contains("\"userId\":\"42\"")
                .contains("\"taskTitle\":\"Finaliser API\"")
                .contains("\"dueDate\":\"2026-12-28\"");
    }
}