package tn.esprit.autoloc.auditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record DossierRequest(
        @NotBlank String organizationId,
        @NotBlank String requestedBy,
        @NotNull Instant from,
        @NotNull Instant to) {
}