package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskDto(UUID id, UUID projectId, String title, String status, String priority,
                      LocalDate dueDate, LocalDateTime createdAt) {
}