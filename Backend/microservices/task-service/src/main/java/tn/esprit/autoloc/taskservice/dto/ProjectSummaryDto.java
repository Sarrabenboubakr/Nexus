package tn.esprit.autoloc.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectSummaryDto(
        UUID id,
        UUID organizationId,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        String priority
) {
}
