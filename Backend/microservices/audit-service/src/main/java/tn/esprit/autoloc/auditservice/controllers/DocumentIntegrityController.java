package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.dto.DocumentIntegrityReport;
import tn.esprit.autoloc.auditservice.services.DocumentIntegrityService;

@RestController
@RequestMapping("/api/audit/integrity")
@RequiredArgsConstructor
public class DocumentIntegrityController {

    private final DocumentIntegrityService service;

    @GetMapping("/document/{documentId}")
    public DocumentIntegrityReport checkDocument(@PathVariable String documentId) {
        return service.check(documentId);
    }
}