package tn.esprit.autoloc.taskservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.taskservice.client.ProjectServiceClient;
import tn.esprit.autoloc.taskservice.dto.ProjectMemberDto;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskAssignment;
import tn.esprit.autoloc.taskservice.repository.TaskAssignmentRepository;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import tn.esprit.autoloc.taskservice.service.TaskAssignmentService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TaskAssignmentTests {

    private static final UUID TASK_ID = UUID.fromString("00000000-0000-0000-0000-000000000023");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000011");
    private static final UUID MEMBER_ROW_ID = UUID.fromString("00000000-0000-0000-0000-000000000012");

    private TaskAssignmentRepository repository;
    private TaskAssignmentService service;
    private Task task;

    @BeforeEach
    void setUp() {
        repository = mock(TaskAssignmentRepository.class);
        TaskRepository taskRepository = mock(TaskRepository.class);
        ProjectServiceClient client = mock(ProjectServiceClient.class);
        service = new TaskAssignmentService(repository, taskRepository, client, 40);

        task = new Task();
        ReflectionTestUtils.setField(task, "id", TASK_ID);
        task.setProjectId(PROJECT_ID);
        task.setEstimatedHours(10);

        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(client.getMembersByProject(PROJECT_ID))
                .thenReturn(List.of(new ProjectMemberDto(MEMBER_ROW_ID, USER_ID, "DEV", "ACTIVE")));
        when(repository.save(any(TaskAssignment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private TaskAssignment request(String userId) {
        TaskAssignment a = new TaskAssignment();
        a.setTask(task);
        a.setUserId(userId);
        a.setAssignedBy(USER_ID);
        return a;
    }

    private void currentHours(long hours) {
        when(repository.sumOpenHours(USER_ID.toString(), TASK_ID,
                TaskAssignment.AssignmentStatus.REJECTED, Task.TaskStatus.DONE)).thenReturn(hours);
    }

    private void assertRefused(String userId, String message) {
        assertThatThrownBy(() -> service.createAssignment(request(userId)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining(message);
        verify(repository, never()).save(any());
    }

    @Test
    void exactly40Hours_isAccepted() {
        currentHours(30);

        TaskAssignment saved = service.createAssignment(request(USER_ID.toString()));

        assertThat(saved.getStatus()).isEqualTo(TaskAssignment.AssignmentStatus.PENDING);
    }

    @Test
    void over40Hours_isRefused() {
        currentHours(31);
        assertRefused(USER_ID.toString(), "Workload exceeded");
    }

    @Test
    void nonMember_isRefused() {
        assertRefused("00000000-0000-0000-0000-000000000099", "not a member");
    }

    @Test
    void duplicate_isRefused() {
        when(repository.existsByTaskIdAndUserId(TASK_ID, USER_ID.toString())).thenReturn(true);
        assertRefused(USER_ID.toString(), "already assigned");
    }

    @Test
    void doneTask_isRefused() {
        task.setStatus(Task.TaskStatus.DONE);
        assertRefused(USER_ID.toString(), "DONE");
    }

    @Test
    void taskWithoutHours_isRefused() {
        task.setEstimatedHours(null);
        assertRefused(USER_ID.toString(), "estimatedHours");
    }

    @Test
    void raisingHoursOverLimit_isRefused() {
        when(repository.findByTaskIdAndStatusNot(TASK_ID, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(request(USER_ID.toString())));
        currentHours(30);
        Task updated = new Task();
        updated.setEstimatedHours(11);

        assertThatThrownBy(() -> service.checkWorkloadOnUpdate(task, updated))
                .hasMessageContaining("Workload exceeded");
    }
}