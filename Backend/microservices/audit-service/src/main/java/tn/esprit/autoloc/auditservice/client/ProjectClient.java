package tn.esprit.autoloc.auditservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "project-service", fallbackFactory = ProjectClientFallbackFactory.class)
public interface ProjectClient {

    @GetMapping("/api/projects/{id}")
    ProjectDto getProject(@PathVariable("id") UUID id);

    @GetMapping("/api/projects/{id}/milestones")
    List<MilestoneDto> listMilestones(@PathVariable("id") UUID id);
}