package tn.esprit.autoloc.auditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.auditservice.dto.DossierRequest;
import tn.esprit.autoloc.auditservice.entities.AuditExport;
import tn.esprit.autoloc.auditservice.services.AuditExportService;
import tn.esprit.autoloc.auditservice.services.DossierService;

@RestController
@RequestMapping("/api/audit/exports")
@RequiredArgsConstructor
public class DossierController {

    private final DossierService dossierService;
    private final AuditExportService exportService;

    @PostMapping("/dossier")
    public ResponseEntity<AuditExport> request(@Valid @RequestBody DossierRequest request) {
        return ResponseEntity.accepted().body(dossierService.request(request));
    }

    @GetMapping(value = "/{id}/dossier", produces = "application/json")
    public ResponseEntity<String> download(@PathVariable String id) {
        AuditExport export = exportService.findById(id);
        if (export.getContent() == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(export.getContent());
    }
}