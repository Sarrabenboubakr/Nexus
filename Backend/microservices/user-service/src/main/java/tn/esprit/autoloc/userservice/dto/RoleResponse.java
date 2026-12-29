package tn.esprit.autoloc.userservice.dto;
import tn.esprit.autoloc.userservice.model.Role;
import java.time.LocalDateTime;
import java.util.UUID;
public record RoleResponse(UUID id, String name, String description, LocalDateTime createdAt) { public static RoleResponse from(Role r) { return new RoleResponse(r.getId(), r.getName(), r.getDescription(), r.getCreatedAt()); } }
