package tn.esprit.autoloc.userservice.dto;
import tn.esprit.autoloc.userservice.model.RefreshToken;
import java.time.LocalDateTime;
import java.util.UUID;
public record RefreshTokenResponse(UUID id, UUID userId, LocalDateTime expiresAt, LocalDateTime revokedAt, LocalDateTime createdAt, String deviceInfo) { public static RefreshTokenResponse from(RefreshToken t) { return new RefreshTokenResponse(t.getId(), t.getUser().getId(), t.getExpiresAt(), t.getRevokedAt(), t.getCreatedAt(), t.getDeviceInfo()); } }
