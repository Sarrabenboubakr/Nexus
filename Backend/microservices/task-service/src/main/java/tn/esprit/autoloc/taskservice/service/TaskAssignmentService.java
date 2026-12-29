package tn.esprit.autoloc.taskservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.taskservice.client.ProjectServiceClient;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskAssignment;
import tn.esprit.autoloc.taskservice.repository.TaskAssignmentRepository;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;

import java.util.List;
import java.util.UUID;

@Service
public class TaskAssignmentService {

    private final TaskAssignmentRepository repository;
    private final TaskRepository taskRepository;
    private final ProjectServiceClient projectServiceClient;
    private final int maxHours;

    public TaskAssignmentService(TaskAssignmentRepository repository,
                                 TaskRepository taskRepository,
                                 ProjectServiceClient projectServiceClient,
                                 @Value("${task.assignment.max-hours:40}") int maxHours) {
        this.repository = repository;
        this.taskRepository = taskRepository;
        this.projectServiceClient = projectServiceClient;
        this.maxHours = maxHours;
    }

    public List<TaskAssignment> getAllAssignments() {
        return repository.findAll();
    }

    public TaskAssignment getAssignmentById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Assignment not found"));
    }

    @Transactional
    public TaskAssignment createAssignment(TaskAssignment assignment) {
        Task task = checkRules(assignment);
        if (repository.existsByTaskIdAndUserId(task.getId(), assignment.getUserId())) {
            throw error(HttpStatus.CONFLICT, "User is already assigned to this task");
        }
        assignment.setTask(task);
        assignment.setStatus(TaskAssignment.AssignmentStatus.PENDING);
        return repository.save(assignment);
    }

    @Transactional
    public TaskAssignment updateAssignment(UUID id, TaskAssignment updated) {
        TaskAssignment assignment = getAssignmentById(id);

        // Un refus reste toujours possible
        if (updated.getStatus() == TaskAssignment.AssignmentStatus.REJECTED) {
            assignment.setStatus(updated.getStatus());
            return repository.save(assignment);
        }

        Task task = checkRules(updated);
        if (repository.existsByTaskIdAndUserIdAndIdNot(task.getId(), updated.getUserId(), id)) {
            throw error(HttpStatus.CONFLICT, "User is already assigned to this task");
        }
        assignment.setTask(task);
        assignment.setUserId(updated.getUserId());
        assignment.setAssignedBy(updated.getAssignedBy());
        assignment.setStatus(updated.getStatus());

        return repository.save(assignment);
    }

    public void deleteAssignment(UUID id) {
        repository.delete(getAssignmentById(id));
    }

    private Task checkRules(TaskAssignment assignment) {
        if (assignment.getTask() == null || assignment.getTask().getId() == null
                || assignment.getUserId() == null || assignment.getAssignedBy() == null) {
            throw error(HttpStatus.BAD_REQUEST, "task.id, userId and assignedBy are required");
        }
        Task task = taskRepository.findById(assignment.getTask().getId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Task not found"));
        if (task.getStatus() == Task.TaskStatus.DONE) {
            throw error(HttpStatus.CONFLICT, "Task is already DONE");
        }
        Integer hours = task.getEstimatedHours();
        if (hours == null || hours <= 0) {
            throw error(HttpStatus.BAD_REQUEST, "Task needs estimatedHours greater than 0");
        }
        boolean isMember = projectServiceClient.getMembersByProject(task.getProjectId())
                .stream()
                .anyMatch(m -> m.userId() != null
                        && String.valueOf(m.userId()).equals(assignment.getUserId()));
        if (!isMember) {
            throw error(HttpStatus.CONFLICT,
                    "User " + assignment.getUserId() + " is not a member of project " + task.getProjectId());
        }
        long current = repository.sumOpenHours(assignment.getUserId(), task.getId(),
                TaskAssignment.AssignmentStatus.REJECTED, Task.TaskStatus.DONE);
        if (current + hours > maxHours) {
            throw error(HttpStatus.CONFLICT,
                    "Workload exceeded: " + current + "h + " + hours + "h > " + maxHours + "h");
        }
        return task;
    }
    public void checkWorkloadOnUpdate(Task existing, Task updated) {
        Task.TaskStatus status = updated.getStatus() != null ? updated.getStatus() : existing.getStatus();
        Integer hours = updated.getEstimatedHours() != null
                ? updated.getEstimatedHours()
                : existing.getEstimatedHours();
        if (status == Task.TaskStatus.DONE || hours == null) {
            return;
        }
        for (TaskAssignment a : repository.findByTaskIdAndStatusNot(
                existing.getId(), TaskAssignment.AssignmentStatus.REJECTED)) {
            long current = repository.sumOpenHours(a.getUserId(), existing.getId(),
                    TaskAssignment.AssignmentStatus.REJECTED, Task.TaskStatus.DONE);
            if (current + hours > maxHours) {
                throw error(HttpStatus.CONFLICT,
                        "Workload exceeded: " + current + "h + " + hours + "h > " + maxHours + "h");
            }
        }
    }
    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

}