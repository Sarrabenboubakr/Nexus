package tn.esprit.autoloc.auditservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Component
public class TaskClientFallbackFactory implements FallbackFactory<TaskClient> {

    @Override
    public TaskClient create(Throwable cause) {
        return new TaskClient() {

            @Override
            public List<TaskDto> listTasks() {
                throw unavailable(cause);
            }

            @Override
            public List<TaskAssignmentDto> listAssignments() {
                throw unavailable(cause);
            }
        };
    }

    private static ResponseStatusException unavailable(Throwable cause) {
        log.warn("task-service injoignable ou en erreur : {}", cause.toString());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "task-service indisponible : audit du projet impossible pour le moment");
    }
}