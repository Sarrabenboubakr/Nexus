package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DocumentDto(
        String id,
        String projectId,
        String name,
        String description,
        String fileType,
        String uploadedBy,
        String status,
        String currentVersionId,
        String createdAt,
        String updatedAt
) {
}