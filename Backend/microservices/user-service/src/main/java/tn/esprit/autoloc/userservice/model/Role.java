package tn.esprit.autoloc.userservice.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "roles", uniqueConstraints = @UniqueConstraint(name = "uk_roles_name", columnNames = "name"))
public class Role {
    @Id @Column(nullable = false, updatable = false)
    private UUID id;
    @Column(nullable = false, unique = true, length = 50)
    private String name;
    @Column(columnDefinition = "text")
    private String description;
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    protected Role() {}
    public Role(String name, String description) { this.id = UUID.randomUUID(); this.name = name; this.description = description; this.createdAt = LocalDateTime.now(); }
    @PrePersist private void initialize() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = LocalDateTime.now(); }
    public void update(String name, String description) { this.name = name; this.description = description; }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
