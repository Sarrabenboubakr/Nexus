package tn.esprit.autoloc.organizationservice.dto;

import java.util.UUID;

public record DocumentDto(UUID id, String name, UUID uploadedBy) {
}