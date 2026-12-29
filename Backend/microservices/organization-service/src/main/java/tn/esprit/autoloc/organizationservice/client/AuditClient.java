package tn.esprit.autoloc.organizationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.autoloc.organizationservice.dto.AuditEventDto;

import java.util.List;

@FeignClient(name = "audit-service")
public interface AuditClient {

    @GetMapping("/api/audit/events")
    List<AuditEventDto> events();
}