package tn.esprit.autoloc.auditservice.client;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        Throwable root = cause;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        log.warn("Appel à user-service en échec : {} | cause racine : {}", cause, root);

        return id -> {
            if (isNotFound(cause)) {
                return null; // utilisateur inexistant
            }
            return new UserDto(id, null, null, null, true); // user-service indisponible
        };
    }

    private boolean isNotFound(Throwable t) {
        while (t != null) {
            if (t instanceof FeignException fe && fe.status() == 404) return true;
            t = t.getCause();
        }
        return false;
    }
}