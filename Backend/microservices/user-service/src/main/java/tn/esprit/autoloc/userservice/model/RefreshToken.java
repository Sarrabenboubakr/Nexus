package tn.esprit.autoloc.userservice.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens", indexes = @Index(name = "ix_refresh_tokens_user_id", columnList = "user_id"))
public class RefreshToken {
    @Id @Column(nullable = false, updatable = false) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_refresh_tokens_user")) private User user;
    @Column(name = "token_hash", nullable = false, length = 255) private String tokenHash;
    @Column(name = "expires_at", nullable = false) private LocalDateTime expiresAt;
    @Column(name = "revoked_at") private LocalDateTime revokedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "device_info", length = 255) private String deviceInfo;
    protected RefreshToken() {}
    public RefreshToken(User user, String tokenHash, LocalDateTime expiresAt, String deviceInfo) { this.id = UUID.randomUUID(); this.user = user; this.tokenHash = tokenHash; this.expiresAt = expiresAt; this.deviceInfo = deviceInfo; this.createdAt = LocalDateTime.now(); }
    @PrePersist private void initialize() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = LocalDateTime.now(); }
    public void revoke() { if (revokedAt == null) revokedAt = LocalDateTime.now(); }
    public UUID getId() { return id; } public User getUser() { return user; } public LocalDateTime getExpiresAt() { return expiresAt; } public LocalDateTime getRevokedAt() { return revokedAt; } public LocalDateTime getCreatedAt() { return createdAt; } public String getDeviceInfo() { return deviceInfo; } public boolean isValidAt(LocalDateTime now) { return revokedAt == null && expiresAt.isAfter(now); }
}
