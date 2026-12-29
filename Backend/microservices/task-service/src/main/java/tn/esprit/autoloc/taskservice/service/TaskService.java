package tn.esprit.autoloc.taskservice.service;

import tn.esprit.autoloc.taskservice.client.ProjectServiceClient;
import tn.esprit.autoloc.taskservice.dto.MilestoneSummaryDto;
import tn.esprit.autoloc.taskservice.dto.ProjectSummaryDto;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.event.TaskStatusChangedEvent;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class TaskService {

    private static final Set<String> CLOSED_PROJECT_STATUSES = Set.of(
            "CLOSED", "COMPLETED", "CANCELLED", "CANCELED", "ARCHIVED"
    );

    private final TaskRepository taskRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ProjectServiceClient projectServiceClient;

    public TaskService(TaskRepository taskRepository,
                       ApplicationEventPublisher eventPublisher,
                       ProjectServiceClient projectServiceClient) {
        this.taskRepository = taskRepository;
        this.eventPublisher = eventPublisher;
        this.projectServiceClient = projectServiceClient;
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public Task getTaskById(UUID id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }

    public Task createTask(Task task) {
        validateTaskWithProject(task);
        task.setStatus(Task.TaskStatus.TODO);
        return taskRepository.save(task);
    }

    @Transactional
    public Task updateTask(UUID id, Task updatedTask) {
        Task task = getTaskById(id);
        validateTaskWithProject(updatedTask);
        Task.TaskStatus oldStatus = task.getStatus();
        Task.TaskStatus newStatus = updatedTask.getStatus();

        task.setProjectId(updatedTask.getProjectId());
        task.setMilestoneId(updatedTask.getMilestoneId());
        task.setTitle(updatedTask.getTitle());
        task.setDescription(updatedTask.getDescription());
        task.setPriority(updatedTask.getPriority());
        if (newStatus != null) {
            task.setStatus(newStatus);
        }
        task.setStartDate(updatedTask.getStartDate());
        task.setDueDate(updatedTask.getDueDate());
        if (updatedTask.getEstimatedHours() != null) {
            task.setEstimatedHours(updatedTask.getEstimatedHours());
        }

        Task savedTask = taskRepository.save(task);

        if (newStatus != null && !Objects.equals(oldStatus, newStatus)) {
            eventPublisher.publishEvent(new TaskStatusChangedEvent(
                    savedTask.getId(),
                    savedTask.getProjectId(),
                    oldStatus != null ? oldStatus.name() : null,
                    newStatus.name(),
                    Instant.now()
            ));
        }

        return savedTask;
    }

    public void deleteTask(UUID id) {
        taskRepository.delete(getTaskById(id));
    }

    private void validateTaskWithProject(Task task) {
        if (task.getProjectId() == null) {
            throw badRequest("projectId is required");
        }
        if (task.getTitle() == null || task.getTitle().isBlank()) {
            throw badRequest("title is required");
        }
        if (task.getEstimatedHours() != null && task.getEstimatedHours() <= 0) {
            throw badRequest("estimatedHours must be greater than 0");
        }
        LocalDate start = task.getStartDate();
        LocalDate due = task.getDueDate();
        if (start != null && due != null && start.isAfter(due)) {
            throw badRequest("startDate cannot be after dueDate");
        }

        ProjectSummaryDto project = projectServiceClient.getProjectById(task.getProjectId());
        if (project.status() != null
                && CLOSED_PROJECT_STATUSES.contains(project.status().trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Project " + task.getProjectId() + " has status " + project.status());
        }
        checkWithinProject(start, project);
        checkWithinProject(due, project);

        if (task.getMilestoneId() != null) {
            MilestoneSummaryDto milestone = projectServiceClient
                    .getMilestonesByProject(task.getProjectId())
                    .stream()
                    .filter(m -> m.id() != null && m.id().equals(task.getMilestoneId()))
                    .findFirst()
                    .orElseThrow(() -> badRequest(
                            "Milestone does not belong to project " + task.getProjectId()));
            if (due != null && milestone.dueDate() != null && due.isAfter(milestone.dueDate())) {
                throw badRequest("dueDate cannot be after milestone dueDate (" + milestone.dueDate() + ")");
            }
        }
    }

    private void checkWithinProject(LocalDate date, ProjectSummaryDto project) {
        if (date == null) {
            return;
        }
        if (project.startDate() != null && date.isBefore(project.startDate())) {
            throw badRequest("Task date is before project startDate (" + project.startDate() + ")");
        }
        if (project.endDate() != null && date.isAfter(project.endDate())) {
            throw badRequest("Task date is after project endDate (" + project.endDate() + ")");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}