package tn.esprit.autoloc.collaborationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.autoloc.collaborationservice.dto.ProjectDTO;

@FeignClient(name = "project-service") // Doit correspondre au nom dans Eureka
public interface ProjectClient {

    @GetMapping("/api/projects/{id}")
    ProjectDTO getProjectById(@PathVariable("id") String id);
}