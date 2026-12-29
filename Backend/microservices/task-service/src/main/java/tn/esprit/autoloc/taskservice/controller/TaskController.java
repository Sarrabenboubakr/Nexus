package tn.esprit.autoloc.taskservice.controller;

import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.service.TaskAssignmentService;
import tn.esprit.autoloc.taskservice.service.TaskService;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;
    private final TaskAssignmentService assignmentService;

    public TaskController(TaskService taskService, TaskAssignmentService assignmentService) {
        this.taskService = taskService;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/{id}")
    public Task getTaskById(@PathVariable UUID id) {
        return taskService.getTaskById(id);
    }

    @PostMapping
    public Task createTask(@RequestBody Task task) {
        return taskService.createTask(task);
    }

    @PutMapping("/{id}")
    public Task updateTask(@PathVariable UUID id,
                           @RequestBody Task task) {
        assignmentService.checkWorkloadOnUpdate(taskService.getTaskById(id), task);
        return taskService.updateTask(id, task);
    }

    @DeleteMapping("/{id}")
    public void deleteTask(@PathVariable UUID id) {
        taskService.deleteTask(id);
    }
}