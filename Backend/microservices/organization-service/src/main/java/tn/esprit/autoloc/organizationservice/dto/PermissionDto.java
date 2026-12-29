package tn.esprit.autoloc.organizationservice.dto;

import java.util.UUID;

public record PermissionDto(UUID id, UUID userId, String permissionType) {
}