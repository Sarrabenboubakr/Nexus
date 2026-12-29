package tn.esprit.autoloc.organizationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.autoloc.organizationservice.dto.DocumentDto;
import tn.esprit.autoloc.organizationservice.dto.PermissionDto;

import java.util.List;

@FeignClient(name = "document-service")
public interface DocumentClient {

    @GetMapping("/api/documents")
    List<DocumentDto> documents();

    @GetMapping("/api/document-permissions")
    List<PermissionDto> permissions();
}