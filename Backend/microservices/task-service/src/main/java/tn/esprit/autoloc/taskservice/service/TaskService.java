
package tn.esprit.autoloc.taskservice.service;

import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.event.TaskStatusChangedEvent;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TaskService(TaskRepository taskRepository,
                       ApplicationEventPublisher eventPublisher) {
        this.taskRepository = taskRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found"));
    }

    public Task createTask(Task task) {
        return taskRepository.save(task);
    }

    @Transactional
    public Task updateTask(Long id, Task updatedTask) {
        Task task = getTaskById(id);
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

    public void deleteTask(Long id) {
        taskRepository.delete(getTaskById(id));
    }
}
