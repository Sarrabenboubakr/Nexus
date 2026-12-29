package tn.esprit.autoloc.projectservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.projectservice.entity.ProjectMember;
import tn.esprit.autoloc.projectservice.service.ProjectMemberService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ProjectMemberController {

    private final ProjectMemberService service;

    @PostMapping("/api/projects/{projectId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectMember create(@PathVariable UUID projectId, @Valid @RequestBody ProjectMember m) {
        return service.create(projectId, m);
    }

    @GetMapping("/api/projects/{projectId}/members")
    public List<ProjectMember> byProject(@PathVariable UUID projectId) {
        return service.findByProject(projectId);
    }

    @GetMapping("/api/members/{id}")
    public ProjectMember one(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PutMapping("/api/members/{id}")
    public ProjectMember update(@PathVariable UUID id, @Valid @RequestBody ProjectMember m) {
        return service.update(id, m);
    }

    @DeleteMapping("/api/members/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}