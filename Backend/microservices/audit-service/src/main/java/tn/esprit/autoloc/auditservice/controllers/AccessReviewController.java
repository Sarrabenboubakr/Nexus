package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.dto.AccessReviewReport;
import tn.esprit.autoloc.auditservice.services.AccessReviewService;

@RestController
@RequestMapping("/api/audit/access-review")
@RequiredArgsConstructor
public class AccessReviewController {

    private final AccessReviewService service;

    @GetMapping("/organization/{organizationId}")
    public AccessReviewReport review(@PathVariable String organizationId) {
        return service.review(organizationId);
    }
}