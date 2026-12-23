package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectDto(Integer id, String name, String status,
                         LocalDate startDate, LocalDate endDate, LocalDateTime createdAt) {
}