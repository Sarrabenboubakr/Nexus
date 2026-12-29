package tn.esprit.autoloc.auditservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Component
public class DocumentPermissionClientFallbackFactory implements FallbackFactory<DocumentPermissionClient> {

    @Override
    public DocumentPermissionClient create(Throwable cause) {
        return () -> {
            log.warn("document-service injoignable ou en erreur : {}", cause.toString());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "document-service indisponible : revue des accès impossible pour le moment");
        };
    }
}