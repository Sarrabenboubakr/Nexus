package tn.esprit.autoloc.documentservice.dto;

import java.util.UUID;

public record ProjectResponse(Integer id, UUID organizationId, String status) {
}