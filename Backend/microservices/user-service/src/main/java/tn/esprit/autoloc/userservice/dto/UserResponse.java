package tn.esprit.autoloc.userservice.dto;

import tn.esprit.autoloc.userservice.model.User;
import tn.esprit.autoloc.userservice.model.UserStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        UserStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                user.getPhone(), user.getStatus(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
