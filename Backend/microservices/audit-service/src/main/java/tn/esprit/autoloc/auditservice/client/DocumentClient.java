package tn.esprit.autoloc.auditservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "document-service", fallbackFactory = DocumentClientFallbackFactory.class)
public interface DocumentClient {

    @GetMapping("/api/documents/{id}")
    DocumentDto getDocument(@PathVariable("id") String id);

    @GetMapping("/api/document-versions")
    List<DocumentVersionDto> listVersions();
}