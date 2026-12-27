package tn.esprit.autoloc.userservice.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_roles", uniqueConstraints = @UniqueConstraint(name = "uk_user_roles_user_role", columnNames = {"user_id", "role_id"}))
public class UserRole {
    @Id @Column(nullable = false, updatable = false) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_roles_user")) private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "role_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_roles_role")) private Role role;
    @Column(name = "assigned_at", nullable = false, updatable = false) private LocalDateTime assignedAt;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "assigned_by", foreignKey = @ForeignKey(name = "fk_user_roles_assigned_by")) private User assignedBy;
    protected UserRole() {}
    public UserRole(User user, Role role, User assignedBy) { this.id = UUID.randomUUID(); this.user = user; this.role = role; this.assignedBy = assignedBy; this.assignedAt = LocalDateTime.now(); }
    @PrePersist private void initialize() { if (id == null) id = UUID.randomUUID(); if (assignedAt == null) assignedAt = LocalDateTime.now(); }
    public UUID getId() { return id; } public User getUser() { return user; } public Role getRole() { return role; } public LocalDateTime getAssignedAt() { return assignedAt; } public User getAssignedBy() { return assignedBy; }
}
