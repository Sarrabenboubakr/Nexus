package tn.esprit.autoloc.auditservice.dto;

import java.util.List;

public record ChainVerificationReport(
        boolean valid,
        int checkedEntries,
        long unchainedEntries,
        List<Anomaly> anomalies) {

    public record Anomaly(String logId, String problem) {
    }
}