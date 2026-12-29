package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.auditservice.dto.ChainVerificationReport;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChainVerificationService {

    private final AuditLogRepository repository;
    private final AuditChainService chainService;

    public ChainVerificationReport verify() {
        List<AuditLog> chain = repository.findByChainIndexIsNotNullOrderByChainIndexAsc();        List<ChainVerificationReport.Anomaly> anomalies = new ArrayList<>();
        String expectedPrevious = "0".repeat(64);

        for (AuditLog entry : chain) {
            if (!expectedPrevious.equals(entry.getPreviousHash())) {
                anomalies.add(new ChainVerificationReport.Anomaly(
                        entry.getId(), "Chaîne rompue : ligne précédente supprimée ou modifiée"));
            }
            if (!chainService.computeHash(entry).equals(entry.getCurrentHash())) {
                anomalies.add(new ChainVerificationReport.Anomaly(
                        entry.getId(), "Contenu modifié : l'empreinte ne correspond plus"));
            }
            expectedPrevious = entry.getCurrentHash();
        }

        return new ChainVerificationReport(
                anomalies.isEmpty(),
                chain.size(),
                repository.count() - chain.size(),
                anomalies);
    }
}