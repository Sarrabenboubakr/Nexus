package tn.esprit.autoloc.auditservice.client;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class ProjectClientFallbackFactory implements FallbackFactory<ProjectClient> {

    @Override
    public ProjectClient create(Throwable cause) {
        return new ProjectClient() {

            @Override
            public ProjectDto getProject(UUID id) {
                for (Throwable t = cause; t != null; t = t.getCause()) {
                    if (t instanceof FeignException fe && fe.status() == 404) {
                        return null; // projet inconnu
                    }
                }
                throw unavailable(cause);
            }

            @Override
            public List<MilestoneDto> listMilestones(UUID id) {
                throw unavailable(cause);
            }
        };
    }

    private static ResponseStatusException unavailable(Throwable cause) {
        log.warn("project-service injoignable ou en erreur : {}", cause.toString());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "project-service indisponible : audit du projet impossible pour le moment");
    }
}