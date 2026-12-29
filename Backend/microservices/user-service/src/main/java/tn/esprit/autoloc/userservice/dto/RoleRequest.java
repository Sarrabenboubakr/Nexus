package tn.esprit.autoloc.userservice.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record RoleRequest(@NotBlank @Size(max = 50) String name, @Size(max = 10000) String description) {}
