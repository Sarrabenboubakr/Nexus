package tn.esprit.autoloc.userservice.dto;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
public record UserRoleRequest(@NotNull UUID userId, @NotNull UUID roleId, UUID assignedBy) {}
