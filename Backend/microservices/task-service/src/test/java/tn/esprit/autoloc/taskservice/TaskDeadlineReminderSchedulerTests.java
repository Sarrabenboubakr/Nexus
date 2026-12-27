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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TaskDeadlineReminderSchedulerTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 28);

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

    private Task buildTask(Long id, Long projectId, String title, Task.TaskStatus status, LocalDate dueDate) {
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
        assignment.setAssignedBy(99L);
        assignment.setStatus(status);
        return assignment;
    }

    @Test
    void taskDueTomorrow_publishesPersistentReminderForNonRejectedAssignees() {
        Task task = buildTask(1L, 10L, "Finaliser API", Task.TaskStatus.IN_PROGRESS, TOMORROW);
        TaskAssignment accepted = buildAssignment(task, "42", TaskAssignment.AssignmentStatus.ACCEPTED);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(1L, TaskAssignment.AssignmentStatus.REJECTED))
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
        assertThat(event.taskId()).isEqualTo(1L);
        assertThat(event.projectId()).isEqualTo(10L);
        assertThat(event.userId()).isEqualTo("42");
        assertThat(event.taskTitle()).isEqualTo("Finaliser API");
        assertThat(event.dueDate()).isEqualTo(TOMORROW);

        MessageProperties props = new MessageProperties();
        props.setHeader("__TypeId__", TaskDeadlineReminderEvent.class.getName());
        Message message = mppCaptor.getValue().postProcessMessage(new Message(new byte[0], props));
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo("1:42:2026-12-28");
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(message.getMessageProperties().getHeaders()).doesNotContainKey("__TypeId__");
    }

    @Test
    void taskDueInThreeDays_publishesNothing() {
        Task taskIn3Days = buildTask(2L, 10L, "Plus tard", Task.TaskStatus.TODO, TODAY.plusDays(3));
        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(taskIn3Days));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void doneTaskDueTomorrow_publishesNothing() {
        Task doneTask = buildTask(3L, 10L, "Déjà finie", Task.TaskStatus.DONE, TOMORROW);
        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(doneTask));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void rejectedAssignment_isIgnored() {
        Task task = buildTask(4L, 10L, "Tâche", Task.TaskStatus.TODO, TOMORROW);
        TaskAssignment rejected = buildAssignment(task, "55", TaskAssignment.AssignmentStatus.REJECTED);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(4L, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(rejected));

        int count = scheduler.sendTomorrowDeadlineReminders();

        assertThat(count).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void runningSchedulerTwiceSameDay_doesNotPublishDuplicate() {
        Task task = buildTask(5L, 10L, "Tâche urgente", Task.TaskStatus.TODO, TOMORROW);
        TaskAssignment pending = buildAssignment(task, "77", TaskAssignment.AssignmentStatus.PENDING);

        when(taskRepository.findByDueDateAndStatusNot(TOMORROW, Task.TaskStatus.DONE)).thenReturn(List.of(task));
        when(taskAssignmentRepository.findByTaskIdAndStatusNot(5L, TaskAssignment.AssignmentStatus.REJECTED))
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
        TaskDeadlineReminderEvent event = new TaskDeadlineReminderEvent(1L, 10L, "42", "Finaliser API", TOMORROW);

        Message message = converter.toMessage(event, new MessageProperties());
        String json = new String(message.getBody(), StandardCharsets.UTF_8);

        assertThat(json)
                .contains("\"taskId\":1")
                .contains("\"projectId\":10")
                .contains("\"userId\":\"42\"")
                .contains("\"taskTitle\":\"Finaliser API\"")
                .contains("\"dueDate\":\"2026-12-28\"");
    }
}