package tn.esprit.autoloc.organizationservice.client;

import tn.esprit.autoloc.organizationservice.dto.UserDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.UUID;

// "user-service" = nom enregistre dans Eureka
@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/users/{id}")
    UserDto findById(@PathVariable("id") UUID id);
}