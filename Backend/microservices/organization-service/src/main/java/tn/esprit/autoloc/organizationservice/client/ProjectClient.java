package tn.esprit.autoloc.organizationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "PROJECT-SERVICE")
public interface ProjectClient {
    // CHANGEMENT : l'ID est maintenant un Integer
    @GetMapping("/api/projects/{id}")
    Object getProjectById(@PathVariable("id") Integer id);
}