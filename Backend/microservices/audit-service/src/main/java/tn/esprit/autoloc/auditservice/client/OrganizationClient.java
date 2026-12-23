package tn.esprit.autoloc.auditservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "organization-service", fallbackFactory = OrganizationClientFallbackFactory.class)
public interface OrganizationClient {

    @GetMapping("/api/organizations/{id}")
    OrganizationDto getOrganization(@PathVariable("id") String id);

    @GetMapping("/api/organizations/{id}/members")
    List<MemberDto> listMembers(@PathVariable("id") String id);
}