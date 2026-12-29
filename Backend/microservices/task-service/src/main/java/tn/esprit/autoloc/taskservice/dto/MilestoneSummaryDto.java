package tn.esprit.autoloc.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MilestoneSummaryDto(
        Integer id,
        Long projectId,
        String name,
        LocalDate dueDate,
        String status
) {
}