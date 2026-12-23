package tn.esprit.autoloc.auditservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

// contextId : deux clients Feign visent document-service, il faut les distinguer
@FeignClient(name = "document-service", contextId = "documentPermissionClient",
        fallbackFactory = DocumentPermissionClientFallbackFactory.class)
public interface DocumentPermissionClient {

    @GetMapping("/api/document-permissions")
    List<DocumentPermissionDto> listPermissions();
}