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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TaskAssignmentTests {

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
        ReflectionTestUtils.setField(task, "id", 23L);
        task.setProjectId(1L);
        task.setEstimatedHours(10);

        when(taskRepository.findById(23L)).thenReturn(Optional.of(task));
        when(client.getMembersByProject(1L))
                .thenReturn(List.of(new ProjectMemberDto(1L, 1L, "DEV", "ACTIVE")));
        when(repository.save(any(TaskAssignment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private TaskAssignment request(String userId) {
        TaskAssignment a = new TaskAssignment();
        a.setTask(task);
        a.setUserId(userId);
        a.setAssignedBy(1L);
        return a;
    }

    private void currentHours(long hours) {
        when(repository.sumOpenHours("1", 23L,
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

        TaskAssignment saved = service.createAssignment(request("1"));

        assertThat(saved.getStatus()).isEqualTo(TaskAssignment.AssignmentStatus.PENDING);
    }

    @Test
    void over40Hours_isRefused() {
        currentHours(31);
        assertRefused("1", "Workload exceeded");
    }

    @Test
    void nonMember_isRefused() {
        assertRefused("99", "not a member");
    }

    @Test
    void duplicate_isRefused() {
        when(repository.existsByTaskIdAndUserId(23L, "1")).thenReturn(true);
        assertRefused("1", "already assigned");
    }

    @Test
    void doneTask_isRefused() {
        task.setStatus(Task.TaskStatus.DONE);
        assertRefused("1", "DONE");
    }

    @Test
    void taskWithoutHours_isRefused() {
        task.setEstimatedHours(null);
        assertRefused("1", "estimatedHours");
    }

    @Test
    void raisingHoursOverLimit_isRefused() {
        when(repository.findByTaskIdAndStatusNot(23L, TaskAssignment.AssignmentStatus.REJECTED))
                .thenReturn(List.of(request("1")));
        currentHours(30);
        Task updated = new Task();
        updated.setEstimatedHours(11);

        assertThatThrownBy(() -> service.checkWorkloadOnUpdate(task, updated))
                .hasMessageContaining("Workload exceeded");
    }
}