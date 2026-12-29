package tn.esprit.autoloc.auditservice.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectGovernanceReport(
        UUID projectId,
        String projectName,
        String projectStatus,
        Instant auditedAt,
        int complianceScore,          // 100 moins les pénalités, jamais sous 0
        String level,                 // COMPLIANT, WARNING ou NON_COMPLIANT
        int totalTasks,
        List<Violation> violations,
        List<TimelineEntry> timeline  // événements triés par date
) {
    public record Violation(String rule, String severity, int penalty,
                            String message, List<UUID> elementIds) {
    }

    public record TimelineEntry(LocalDate date, String type, String description) {
    }
}