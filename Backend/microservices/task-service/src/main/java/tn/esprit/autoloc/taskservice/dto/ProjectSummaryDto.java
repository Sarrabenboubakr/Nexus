package tn.esprit.autoloc.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectSummaryDto(
        Integer id,
        Integer organizationId,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        String priority
) {
}
