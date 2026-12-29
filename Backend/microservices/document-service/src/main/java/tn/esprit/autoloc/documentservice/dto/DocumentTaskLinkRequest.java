package tn.esprit.autoloc.documentservice.dto;

import jakarta.validation.constraints.NotNull;

public record DocumentTaskLinkRequest(@NotNull Long taskId) {
}