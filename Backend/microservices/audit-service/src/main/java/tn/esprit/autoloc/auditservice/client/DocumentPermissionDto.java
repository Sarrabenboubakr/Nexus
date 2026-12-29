package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DocumentPermissionDto(String id, String documentId, String userId,
                                    String permissionType, String grantedBy) {
}