package tn.esprit.autoloc.collaborationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.autoloc.collaborationservice.dto.UserDTO;

@FeignClient(name = "user-service") // Doit correspondre au nom dans Eureka
public interface UserClient {

    @GetMapping("/api/users/{id}")
    UserDTO getUserById(@PathVariable("id") String id);
}