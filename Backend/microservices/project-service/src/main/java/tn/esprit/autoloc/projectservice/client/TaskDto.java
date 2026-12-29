package tn.esprit.autoloc.projectservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
@JsonIgnoreProperties(ignoreUnknown = true)
public record TaskDto(Long projectId, String status) {
}