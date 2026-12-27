package tn.esprit.autoloc.organizationservice.client;

import tn.esprit.autoloc.organizationservice.dto.UserDto;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;

@Component
public class UserDirectory {

    private final UserClient client;

    public UserDirectory(UserClient client) {
        this.client = client;
    }

    public Optional<UserDto> find(UUID id) {
        try {
            return Optional.of(client.findById(id));
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "user-service indisponible");
        }
    }
}