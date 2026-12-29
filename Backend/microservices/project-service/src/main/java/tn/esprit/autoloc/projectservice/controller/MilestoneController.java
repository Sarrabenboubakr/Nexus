package tn.esprit.autoloc.projectservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.projectservice.entity.Milestone;
import tn.esprit.autoloc.projectservice.service.MilestoneService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MilestoneController {

    private final MilestoneService service;

    @PostMapping("/api/projects/{projectId}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    public Milestone create(@PathVariable UUID projectId, @Valid @RequestBody Milestone m) {
        return service.create(projectId, m);
    }

    @GetMapping("/api/projects/{projectId}/milestones")
    public List<Milestone> byProject(@PathVariable UUID projectId) {
        return service.findByProject(projectId);
    }

    @GetMapping("/api/milestones/{id}")
    public Milestone one(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PutMapping("/api/milestones/{id}")
    public Milestone update(@PathVariable UUID id, @Valid @RequestBody Milestone m) {
        return service.update(id, m);
    }

    @DeleteMapping("/api/milestones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}