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
public class OrganizationClientFallbackFactory implements FallbackFactory<OrganizationClient> {

    @Override
    public OrganizationClient create(Throwable cause) {
        return new OrganizationClient() {

            @Override
            public OrganizationDto getOrganization(String id) {
                for (Throwable t = cause; t != null; t = t.getCause()) {
                    if (t instanceof FeignException fe && fe.status() == 404) {
                        return null; // organisation inconnue
                    }
                }
                throw unavailable(cause);
            }

            @Override
            public List<MemberDto> listMembers(String id) {
                throw unavailable(cause);
            }
        };
    }

    private static ResponseStatusException unavailable(Throwable cause) {
        log.warn("organization-service injoignable ou en erreur : {}", cause.toString());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "organization-service indisponible : revue des accès impossible pour le moment");
    }
}