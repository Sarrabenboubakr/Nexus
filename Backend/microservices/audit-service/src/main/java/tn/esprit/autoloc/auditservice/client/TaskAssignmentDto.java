package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskAssignmentDto(Long id, Long userId, Long assignedBy, String status,
                                LocalDateTime assignedAt, TaskRef task) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TaskRef(Long id) {
    }
}