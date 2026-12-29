package tn.esprit.autoloc.userservice.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;
public record RefreshTokenCreateRequest(@NotNull UUID userId, @NotBlank @Size(max = 4096) String token, @NotNull LocalDateTime expiresAt, @Size(max = 255) String deviceInfo) {}
