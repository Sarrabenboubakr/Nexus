package tn.esprit.autoloc.documentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.esprit.autoloc.documentservice.dto.TaskResponse;
import tn.esprit.autoloc.documentservice.dto.TaskWorkflowStatusRequest;

@FeignClient(name = "task-service")
public interface TaskClient {

    @GetMapping("/api/tasks/{id}")
    TaskResponse findById(@PathVariable("id") Long id);

    @PutMapping("/api/tasks/{id}/workflow")
    TaskResponse updateWorkflowStatus(@PathVariable("id") Long id,
                                      @RequestBody TaskWorkflowStatusRequest request);
}