package tn.esprit.autoloc.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MilestoneSummaryDto(
        UUID id,
        UUID projectId,
        String name,
        LocalDate dueDate,
        String status
) {
}