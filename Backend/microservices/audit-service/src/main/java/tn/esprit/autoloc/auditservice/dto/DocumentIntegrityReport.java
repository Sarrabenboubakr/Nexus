package tn.esprit.autoloc.auditservice.dto;

import java.time.Instant;
import java.util.List;

public record DocumentIntegrityReport(
        String documentId,
        String documentName,
        Verdict documentVerdict,
        Instant checkedAt,
        int intactCount,
        int alteredCount,
        int untracedCount,
        int alertsCreated,
        List<VersionCheck> versions
) {

    public enum Verdict { INTACT, ALTERE, NON_TRACE }

    public record VersionCheck(
            String versionId,
            Integer versionNumber,
            Boolean locked,
            String validationStatus,
            Verdict verdict,
            String reason,
            String currentHash,
            String recordedHash,
            Instant recordedAt,
            String depositEventId,
            boolean alertCreated
    ) {
    }
}