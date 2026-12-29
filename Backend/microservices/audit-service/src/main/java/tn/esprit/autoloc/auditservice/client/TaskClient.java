package tn.esprit.autoloc.auditservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@FeignClient(name = "task-service", fallbackFactory = TaskClientFallbackFactory.class)
public interface TaskClient {

    @GetMapping("/api/tasks")
    List<TaskDto> listTasks();

    @GetMapping("/api/task-assignments")
    List<TaskAssignmentDto> listAssignments();
}