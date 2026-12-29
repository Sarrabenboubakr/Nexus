package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskDto(Long id, Long projectId, String title, String status, String priority,
                      LocalDate dueDate, LocalDateTime createdAt) {
}