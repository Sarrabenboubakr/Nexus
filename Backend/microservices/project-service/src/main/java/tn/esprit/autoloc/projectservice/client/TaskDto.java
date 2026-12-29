package tn.esprit.autoloc.projectservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskDto(UUID projectId, String status) {
}