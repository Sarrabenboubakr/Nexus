
package tn.esprit.autoloc.projectservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;
import java.util.UUID;

@FeignClient(name = "organization-service")
public interface OrganizationClient {

    @GetMapping("/api/organizations/{id}")
    Map<String, Object> getOrganizationById(@PathVariable("id") UUID id);
}
