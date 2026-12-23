package tn.esprit.autoloc.auditservice.client;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Component
public class DocumentClientFallbackFactory implements FallbackFactory<DocumentClient> {

    @Override
    public DocumentClient create(Throwable cause) {
        return new DocumentClient() {

            @Override
            public DocumentDto getDocument(String id) {
                if (isNotFound(cause)) {
                    return null; // document inconnu : le service appelant décidera du 404
                }
                throw unavailable(cause);
            }

            @Override
            public List<DocumentVersionDto> listVersions() {
                throw unavailable(cause);
            }
        };
    }

    private static boolean isNotFound(Throwable t) {
        Throwable current = t;
        while (current != null) {
            if (current instanceof FeignException fe && fe.status() == 404) {
                return true;
            }
            current = (current.getCause() == current) ? null : current.getCause();
        }
        return false;
    }

    private static Throwable rootCause(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root;
    }

    private static ResponseStatusException unavailable(Throwable cause) {
        Throwable root = rootCause(cause);
        log.warn("document-service injoignable ou en erreur : {} - {}",
                root.getClass().getSimpleName(), root.getMessage());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "document-service indisponible : contrôle d'intégrité impossible pour le moment");
    }
}