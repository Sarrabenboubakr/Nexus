package tn.esprit.autoloc.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectMemberDto(Long id, Long userId, String role, String status) {
}