package tn.esprit.autoloc.documentservice.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DocumentReviewSubmitRequest(@NotNull Long taskId, UUID submittedBy) {
}