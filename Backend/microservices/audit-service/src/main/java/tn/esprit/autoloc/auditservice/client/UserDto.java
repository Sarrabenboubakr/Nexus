package tn.esprit.autoloc.auditservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDto(String id, String firstName, String lastName, String email, Boolean degraded) {

    public UserDto {
        if (degraded == null) {
            degraded = false;
        }
    }
}