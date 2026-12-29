package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DocumentVersionDto(
        String id,
        String documentId,
        Integer versionNumber,
        String fileUrl,
        String storageKey,
        Long fileSize,
        String sha256Hash,
        String uploadedBy,
        String validationStatus,
        Boolean locked,
        String createdAt
) {
}