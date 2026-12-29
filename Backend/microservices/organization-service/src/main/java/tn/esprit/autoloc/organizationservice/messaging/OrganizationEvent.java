package tn.esprit.autoloc.organizationservice.messaging;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

// type = routing key, ex. "member.removed"
public record OrganizationEvent(UUID eventId, String type, LocalDateTime occurredAt, Map<String, Object> data) {

    public static OrganizationEvent of(String type, Map<String, Object> data) {
        return new OrganizationEvent(UUID.randomUUID(), type, LocalDateTime.now(), data);
    }
}