package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.auditservice.dto.DossierRequest;
import tn.esprit.autoloc.auditservice.entities.AuditExport;
import tn.esprit.autoloc.auditservice.repositories.*;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DossierService {

    private final AuditExportRepository exports;
    private final AuditLogRepository logs;
    private final AuditSecurityRepository alerts;
    private final RabbitTemplate rabbit;
    private final TopicExchange nexusExchange;
    private final ObjectMapper mapper;

    public AuditExport request(DossierRequest request) {
        AuditExport export = exports.save(AuditExport.builder()
                .organizationId(request.organizationId())
                .requestedBy(request.requestedBy())
                .exportFormat("JSON")
                .filters(mapper.writeValueAsString(request))
                .build());
        rabbit.convertAndSend(nexusExchange.getName(), "dossier.requested",
                Map.of("exportId", export.getId()));
        return export;
    }

    public void generate(String exportId) {
        AuditExport export = exports.findById(exportId).orElse(null);
        if (export == null || !"PENDING".equals(export.getStatus())) return;

        try {
            DossierRequest r = mapper.readValue(export.getFilters(), DossierRequest.class);
            var events = logs.findAll().stream()
                    .filter(l -> r.organizationId().equals(l.getOrganizationId())
                            && inPeriod(l.getCreatedAt(), r))
                    .toList();
            var security = alerts.findAll().stream()
                    .filter(a -> r.organizationId().equals(a.getOrganizationId())
                            && inPeriod(a.getDetectedAt(), r))
                    .toList();

            export.setContent(mapper.writeValueAsString(
                    Map.of("events", events, "alerts", security)));
            export.setFileUrl("/api/audit/exports/" + exportId + "/dossier");
            export.setStatus("COMPLETED");
        } catch (Exception e) {
            e.printStackTrace();
            export.setStatus("FAILED");
        }
        export.setCompletedAt(Instant.now());
        exports.save(export);

        rabbit.convertAndSend(nexusExchange.getName(), "dossier.ready", Map.of(
                "exportId", exportId,
                "status", export.getStatus()));
    }

    private boolean inPeriod(Instant date, DossierRequest r) {
        return date != null && !date.isBefore(r.from()) && !date.isAfter(r.to());
    }
}