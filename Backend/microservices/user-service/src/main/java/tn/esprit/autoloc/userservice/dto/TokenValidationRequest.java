package tn.esprit.autoloc.userservice.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record TokenValidationRequest(@NotBlank @Size(max = 4096) String token) {}
