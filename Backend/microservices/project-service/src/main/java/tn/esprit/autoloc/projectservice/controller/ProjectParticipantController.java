package tn.esprit.autoloc.projectservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.projectservice.entity.ProjectParticipant;
import tn.esprit.autoloc.projectservice.service.ProjectParticipantService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ProjectParticipantController {

    private final ProjectParticipantService service;

    @PostMapping("/api/projects/{projectId}/participants")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectParticipant create(@PathVariable UUID projectId, @Valid @RequestBody ProjectParticipant p) {
        return service.create(projectId, p);
    }

    @GetMapping("/api/projects/{projectId}/participants")
    public List<ProjectParticipant> byProject(@PathVariable UUID projectId) {
        return service.findByProject(projectId);
    }

    @GetMapping("/api/participants/{id}")
    public ProjectParticipant one(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PutMapping("/api/participants/{id}")
    public ProjectParticipant update(@PathVariable UUID id, @Valid @RequestBody ProjectParticipant p) {
        return service.update(id, p);
    }

    @DeleteMapping("/api/participants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}