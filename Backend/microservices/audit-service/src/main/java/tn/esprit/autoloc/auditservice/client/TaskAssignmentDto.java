package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskAssignmentDto(UUID id, String userId, UUID assignedBy, String status,
                                LocalDateTime assignedAt, TaskRef task) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TaskRef(UUID id) {
    }
}