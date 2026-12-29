package tn.esprit.autoloc.auditservice.dto;

import java.time.Instant;
import java.util.List;

public record AccessReviewReport(
        String organizationId,
        String organizationName,
        Instant reviewedAt,
        boolean complete,          // false si user-service n'a pas pu vérifier tous les comptes
        int totalMembers,
        int compliantMembers,
        int complianceScore,       // % de membres sans anomalie parmi les membres vérifiés
        int alertsCreated,
        List<Finding> findings,
        List<String> unverifiedUserIds
) {
    public record Finding(String type, String severity, String userId, String memberStatus,
                          String message, List<String> documentIds) {
    }
}