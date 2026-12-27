package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.dto.ChainVerificationReport;
import tn.esprit.autoloc.auditservice.services.ChainVerificationService;

@RestController
@RequestMapping("/api/audit/chain")
@RequiredArgsConstructor
public class ChainVerificationController {

    private final ChainVerificationService service;

    @GetMapping("/verify")
    public ChainVerificationReport verify() {
        return service.verify();
    }
}