package tn.esprit.autoloc.documentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.esprit.autoloc.documentservice.dto.ProjectResponse;

@FeignClient(name = "project-service")
public interface ProjectClient {

    @GetMapping("/api/projects/{id}")
    ProjectResponse findById(@PathVariable("id") Integer id);

    @PutMapping("/api/projects/{id}/progress")
    ProjectResponse updateProgress(@PathVariable("id") Integer id, @RequestBody ProjectProgressRequest request);

    record ProjectProgressRequest(int validatedDocuments, int totalDocuments) {
    }
}