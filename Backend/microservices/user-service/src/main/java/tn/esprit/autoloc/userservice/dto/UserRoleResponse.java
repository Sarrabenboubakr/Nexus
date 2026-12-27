package tn.esprit.autoloc.userservice.dto;
import tn.esprit.autoloc.userservice.model.UserRole;
import java.time.LocalDateTime;
import java.util.UUID;
public record UserRoleResponse(UUID id, UUID userId, String userFirstName, String userLastName, String userEmail, UUID roleId, String roleName, LocalDateTime assignedAt, UUID assignedBy) { public static UserRoleResponse from(UserRole a) { return new UserRoleResponse(a.getId(), a.getUser().getId(), a.getUser().getFirstName(), a.getUser().getLastName(), a.getUser().getEmail(), a.getRole().getId(), a.getRole().getName(), a.getAssignedAt(), a.getAssignedBy() == null ? null : a.getAssignedBy().getId()); } }
