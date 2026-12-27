package tn.esprit.autoloc.organizationservice.dto;

import java.time.Instant;

public record AuditEventDto(String eventType, String organizationId, String eventData, Instant occurredAt) {
}