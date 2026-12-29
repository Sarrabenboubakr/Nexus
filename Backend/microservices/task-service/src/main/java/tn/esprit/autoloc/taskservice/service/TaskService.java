
package tn.esprit.autoloc.taskservice.service;

import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskReviewHistory;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import tn.esprit.autoloc.taskservice.repository.TaskReviewHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;

import java.util.List;
import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskReviewHistoryRepository taskReviewHistoryRepository;

    public TaskService(TaskRepository taskRepository, TaskReviewHistoryRepository taskReviewHistoryRepository) {
        this.taskRepository = taskRepository;
        this.taskReviewHistoryRepository = taskReviewHistoryRepository;
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }

    public Task createTask(Task task) {
        return taskRepository.save(task);
    }

    public Task updateTask(Long id, Task updatedTask) {
        Task task = getTaskById(id);

        task.setProjectId(updatedTask.getProjectId());
        task.setMilestoneId(updatedTask.getMilestoneId());
        task.setTitle(updatedTask.getTitle());
        task.setDescription(updatedTask.getDescription());
        task.setPriority(updatedTask.getPriority());
        task.setStatus(updatedTask.getStatus());
        task.setStartDate(updatedTask.getStartDate());
        task.setDueDate(updatedTask.getDueDate());

        return taskRepository.save(task);
    }

    public Task updateWorkflowStatus(Long id, Task.TaskStatus nextStatus) {
        Task task = getTaskById(id);
        Task.TaskStatus current = task.getStatus();
        boolean validTransition = (current == Task.TaskStatus.IN_PROGRESS
                && nextStatus == Task.TaskStatus.IN_REVIEW)
                || (current == Task.TaskStatus.IN_REVIEW
                && (nextStatus == Task.TaskStatus.DONE || nextStatus == Task.TaskStatus.TO_FIX
                || nextStatus == Task.TaskStatus.IN_PROGRESS))
                || (current == Task.TaskStatus.TO_FIX && nextStatus == Task.TaskStatus.IN_REVIEW);
        if (current != nextStatus && !validTransition) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Invalid task workflow transition: " + current + " -> " + nextStatus);
        }
        task.setStatus(nextStatus);
        return taskRepository.save(task);
    }

    public List<TaskReviewHistory> getReviewHistory(Long taskId) {
        return taskReviewHistoryRepository.findByTaskIdOrderByCreatedAtDesc(taskId);
    }

    @Transactional
    public void recordReviewDecision(DocumentWorkflowEvent event) {
        UUID reviewId = UUID.fromString(event.reviewId());
        if (taskReviewHistoryRepository.existsByReviewId(reviewId)) {
            return;
        }
        Task task = getTaskById(event.taskId());
        Task.TaskStatus targetStatus = "APPROVED".equalsIgnoreCase(event.decision())
                ? Task.TaskStatus.DONE : Task.TaskStatus.TO_FIX;
        if (task.getStatus() == Task.TaskStatus.IN_REVIEW) {
            task.setStatus(targetStatus);
            taskRepository.save(task);
        }
        taskReviewHistoryRepository.save(new TaskReviewHistory(reviewId, event.taskId(), event.documentId(),
                event.decision(), event.comment(), event.performedBy()));
    }

    public void deleteTask(Long id) {
        taskRepository.delete(getTaskById(id));
    }
}
