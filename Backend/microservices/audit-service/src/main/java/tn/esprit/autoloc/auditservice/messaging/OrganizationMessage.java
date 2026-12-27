package tn.esprit.autoloc.auditservice.messaging;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public record OrganizationMessage(UUID eventId, String type, LocalDateTime occurredAt,
                                  Map<String, Object> data) {
}