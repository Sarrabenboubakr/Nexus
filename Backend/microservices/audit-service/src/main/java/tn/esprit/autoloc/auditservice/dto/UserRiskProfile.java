package tn.esprit.autoloc.auditservice.dto;

import java.time.Instant;
import java.util.List;

public record UserRiskProfile(
        String userId,
        String firstName,
        String lastName,
        String email,
        boolean identityVerified,
        int score,
        String level,
        List<String> reasons,
        int windowDays,
        Instant evaluatedAt) {}