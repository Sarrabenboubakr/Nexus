package tn.esprit.autoloc.auditservice.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.autoloc.auditservice.config.AuditMessagingConfig;
import tn.esprit.autoloc.auditservice.services.DossierService;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class DossierListener {

    private final DossierService service;

    @RabbitListener(queues = AuditMessagingConfig.DOSSIER_QUEUE)
    public void onRequest(Map<String, Object> message) {
        service.generate(String.valueOf(message.get("exportId")));
    }
}