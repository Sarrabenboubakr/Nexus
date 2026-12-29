package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.dto.ProjectGovernanceReport;
import tn.esprit.autoloc.auditservice.services.ProjectGovernanceService;

import java.util.UUID;

@RestController
@RequestMapping("/api/audit/governance")
@RequiredArgsConstructor
public class ProjectGovernanceController {

    private final ProjectGovernanceService service;

    @GetMapping("/project/{projectId}")
    public ProjectGovernanceReport audit(@PathVariable UUID projectId) {
        return service.audit(projectId);
    }
}