
package tn.esprit.autoloc.taskservice.controller;

import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskReviewHistory;
import tn.esprit.autoloc.taskservice.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/{id}")
    public Task getTaskById(@PathVariable Long id) {
        return taskService.getTaskById(id);
    }

    @GetMapping("/{id}/workflow")
    public Task getTaskWorkflow(@PathVariable Long id) {
        return taskService.getTaskById(id);
    }

    @PutMapping("/{id}/workflow")
    public Task updateTaskWorkflow(@PathVariable Long id, @RequestBody WorkflowStatusRequest request) {
        try {
            return taskService.updateWorkflowStatus(id, Task.TaskStatus.valueOf(request.status()));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown task workflow status");
        }
    }

    @GetMapping("/{id}/review-history")
    public List<TaskReviewHistory> getReviewHistory(@PathVariable Long id) {
        taskService.getTaskById(id);
        return taskService.getReviewHistory(id);
    }

    @PostMapping
    public Task createTask(@RequestBody Task task) {
        return taskService.createTask(task);
    }

    @PutMapping("/{id}")
    public Task updateTask(@PathVariable Long id,
                           @RequestBody Task task) {
        return taskService.updateTask(id, task);
    }

    @DeleteMapping("/{id}")
    public void deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
    }

    public record WorkflowStatusRequest(String status) {
    }
}
