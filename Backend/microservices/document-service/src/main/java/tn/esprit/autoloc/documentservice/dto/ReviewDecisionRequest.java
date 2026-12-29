package tn.esprit.autoloc.documentservice.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record ReviewDecisionRequest(@NotBlank String decision, String comment, UUID reviewedBy) {
}