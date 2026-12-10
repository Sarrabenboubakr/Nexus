package tn.esprit.autoloc.auditservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.autoloc.auditservice.dto.UserRiskProfile;
import tn.esprit.autoloc.auditservice.services.UserRiskService;

@RestController
@RequestMapping("/api/audit/risk")
@RequiredArgsConstructor
public class UserRiskController {

    private final UserRiskService service;

    @GetMapping("/user/{userId}")
    public UserRiskProfile riskOfUser(@PathVariable String userId) {
        return service.evaluate(userId);
    }
}