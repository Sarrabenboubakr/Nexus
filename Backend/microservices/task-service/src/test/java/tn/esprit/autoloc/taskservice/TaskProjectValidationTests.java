package tn.esprit.autoloc.taskservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.taskservice.client.ProjectServiceClient;
import tn.esprit.autoloc.taskservice.dto.MilestoneSummaryDto;
import tn.esprit.autoloc.taskservice.dto.ProjectSummaryDto;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import tn.esprit.autoloc.taskservice.service.TaskService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TaskProjectValidationTests {

    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final UUID MISSING_PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-000000099999");
    private static final UUID ORG_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID MILESTONE_ID = UUID.fromString("00000000-0000-0000-0000-000000000005");
    private static final UUID UNKNOWN_MILESTONE_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");

    private TaskRepository taskRepository;
    private ApplicationEventPublisher eventPublisher;
    private ProjectServiceClient projectServiceClient;
    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        projectServiceClient = mock(ProjectServiceClient.class);
        taskService = new TaskService(taskRepository, eventPublisher, projectServiceClient);
    }

    private Task buildTask(UUID projectId, UUID milestoneId, LocalDate startDate, LocalDate dueDate) {
        Task task = new Task();
        task.setProjectId(projectId);
        task.setMilestoneId(milestoneId);
        task.setTitle("Task test");
        task.setStatus(Task.TaskStatus.TODO);
        task.setStartDate(startDate);
        task.setDueDate(dueDate);
        return task;
    }

    private ProjectSummaryDto activeProject() {
        return new ProjectSummaryDto(
                PROJECT_ID, ORG_ID, "Nexus", LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 31), "IN_PROGRESS", "HIGH"
        );
    }

    private void assertRejected(Task task, String code) {
        assertThatThrownBy(() -> taskService.createTask(task))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining(code);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTask_validActiveProject_savesTask() {
        Task task = buildTask(PROJECT_ID, null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 20));
        when(projectServiceClient.getProjectById(PROJECT_ID)).thenReturn(activeProject());
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task saved = taskService.createTask(task);

        assertThat(saved.getTitle()).isEqualTo("Task test");
        verify(projectServiceClient).getProjectById(PROJECT_ID);
        verify(taskRepository).save(task);
    }

    @Test
    void createTask_missingProject_throwsNotFound() {
        Task task = buildTask(MISSING_PROJECT_ID, null, null, null);
        when(projectServiceClient.getProjectById(MISSING_PROJECT_ID)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        );

        assertRejected(task, "404");
    }

    @Test
    void createTask_closedProject_throwsConflict() {
        Task task = buildTask(PROJECT_ID, null, null, null);
        when(projectServiceClient.getProjectById(PROJECT_ID)).thenReturn(new ProjectSummaryDto(
                PROJECT_ID, ORG_ID, "Closed Project", null, null, "COMPLETED", "LOW"
        ));

        assertRejected(task, "409");
    }

    @Test
    void createTask_dueDateAfterProjectEndDate_throwsBadRequest() {
        Task task = buildTask(PROJECT_ID, null, LocalDate.of(2026, 12, 10), LocalDate.of(2027, 3, 1));
        when(projectServiceClient.getProjectById(PROJECT_ID)).thenReturn(activeProject());

        assertRejected(task, "400");
    }

    @Test
    void createTask_dueDateAfterMilestoneDueDate_throwsBadRequest() {
        Task task = buildTask(PROJECT_ID, MILESTONE_ID, LocalDate.of(2026, 12, 10), LocalDate.of(2027, 1, 20));
        when(projectServiceClient.getProjectById(PROJECT_ID)).thenReturn(activeProject());
        when(projectServiceClient.getMilestonesByProject(PROJECT_ID)).thenReturn(List.of(
                new MilestoneSummaryDto(MILESTONE_ID, null, "Sprint 1", LocalDate.of(2027, 1, 10), "IN_PROGRESS")
        ));

        assertRejected(task, "400");
    }

    @Test
    void createTask_unknownMilestone_throwsBadRequest() {
        Task task = buildTask(PROJECT_ID, UNKNOWN_MILESTONE_ID, null, null);
        when(projectServiceClient.getProjectById(PROJECT_ID)).thenReturn(activeProject());
        when(projectServiceClient.getMilestonesByProject(PROJECT_ID)).thenReturn(List.of());

        assertRejected(task, "400");
    }
}