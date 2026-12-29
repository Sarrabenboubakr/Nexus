package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.auditservice.client.DocumentClient;
import tn.esprit.autoloc.auditservice.client.DocumentDto;
import tn.esprit.autoloc.auditservice.client.DocumentVersionDto;
import tn.esprit.autoloc.auditservice.dto.DocumentIntegrityReport;
import tn.esprit.autoloc.auditservice.dto.DocumentIntegrityReport.Verdict;
import tn.esprit.autoloc.auditservice.dto.DocumentIntegrityReport.VersionCheck;
import tn.esprit.autoloc.auditservice.entities.AuditEvent;
import tn.esprit.autoloc.auditservice.entities.AuditSecurity;
import tn.esprit.autoloc.auditservice.repositories.AuditEventRepository;
import tn.esprit.autoloc.auditservice.repositories.AuditSecurityRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIntegrityService {

    public static final String DEPOSIT_EVENT_TYPE = "DOCUMENT_VERSION_UPLOADED";
    public static final String TAMPER_ALERT_TYPE = "DOCUMENT_TAMPERED";

    private static final Pattern HASH_PATTERN =
            Pattern.compile("\"sha256Hash\"\\s*:\\s*\"([0-9a-fA-F]{64})\"");

    private final DocumentClient documentClient;
    private final AuditEventRepository eventRepository;
    private final AuditSecurityRepository securityRepository;

    public DocumentIntegrityReport check(String documentId) {
        DocumentDto document = documentClient.getDocument(documentId);
        if (document == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable : " + documentId);
        }

        List<DocumentVersionDto> versions = documentClient.listVersions().stream()
                .filter(v -> documentId.equals(v.documentId()))
                .sorted(Comparator.comparing(DocumentVersionDto::versionNumber,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<VersionCheck> checks = new ArrayList<>();
        for (DocumentVersionDto version : versions) {
            checks.add(checkVersion(document, version));
        }

        int intact = countVerdict(checks, Verdict.INTACT);
        int altered = countVerdict(checks, Verdict.ALTERE);
        int untraced = countVerdict(checks, Verdict.NON_TRACE);
        int alerts = (int) checks.stream().filter(VersionCheck::alertCreated).count();

        Verdict global;
        if (altered > 0) {
            global = Verdict.ALTERE;
        } else if (untraced > 0 || checks.isEmpty()) {
            global = Verdict.NON_TRACE;
        } else {
            global = Verdict.INTACT;
        }

        return new DocumentIntegrityReport(document.id(), document.name(), global, Instant.now(),
                intact, altered, untraced, alerts, checks);
    }

    private VersionCheck checkVersion(DocumentDto document, DocumentVersionDto version) {
        String currentHash = normalize(version.sha256Hash());

        Optional<AuditEvent> deposit = (version.id() == null)
                ? Optional.empty()
                : eventRepository.findFirstByEventTypeAndEntityIdOrderByOccurredAtAsc(
                DEPOSIT_EVENT_TYPE, version.id());

        if (deposit.isEmpty()) {
            String reason = "Aucun événement de dépôt enregistré dans l'audit pour cette version";
            if ("VALIDATED".equalsIgnoreCase(version.validationStatus())) {
                reason += " (version VALIDATED sans preuve d'intégrité)";
            }
            return result(version, Verdict.NON_TRACE, reason, currentHash, null, null, false);
        }

        AuditEvent event = deposit.get();
        String recordedHash = extractHash(event.getEventData());

        if (recordedHash == null) {
            return result(version, Verdict.NON_TRACE,
                    "L'événement de dépôt ne contient pas de sha256Hash exploitable",
                    currentHash, null, event, false);
        }
        if (currentHash == null) {
            return result(version, Verdict.NON_TRACE,
                    "document-service ne fournit pas de hash pour cette version",
                    currentHash, recordedHash, event, false);
        }
        if (recordedHash.equals(currentHash)) {
            return result(version, Verdict.INTACT,
                    "Le hash actuel correspond au hash enregistré au dépôt",
                    currentHash, recordedHash, event, false);
        }

        boolean created = raiseAlert(document, version, event, recordedHash, currentHash);
        return result(version, Verdict.ALTERE,
                "Le hash actuel ne correspond pas au hash enregistré au dépôt",
                currentHash, recordedHash, event, created);
    }

    private boolean raiseAlert(DocumentDto document, DocumentVersionDto version, AuditEvent deposit,
                               String recordedHash, String currentHash) {
        if (securityRepository.existsByEventIdAndSecurityType(deposit.getId(), TAMPER_ALERT_TYPE)) {
            return false;
        }
        boolean locked = Boolean.TRUE.equals(version.locked());
        String details = ("Version %s du document « %s » (%s) altérée après son dépôt : "
                + "hash actuel %s, hash enregistré au dépôt %s. Version %s, "
                + "statut de validation : %s. Déposée par : %s.")
                .formatted(version.versionNumber(), document.name(), document.id(),
                        currentHash, recordedHash,
                        locked ? "verrouillée (locked) : modification normalement impossible" : "non verrouillée",
                        version.validationStatus(), version.uploadedBy());

        securityRepository.save(AuditSecurity.builder()
                .eventId(deposit.getId())
                .organizationId(deposit.getOrganizationId())
                .securityType(TAMPER_ALERT_TYPE)
                .severity("CRITICAL")
                .details(details)
                .build());

        log.warn("ALERTE CRITICAL : version {} du document {} altérée", version.versionNumber(), document.id());
        return true;
    }

    private static VersionCheck result(DocumentVersionDto version, Verdict verdict, String reason,
                                       String currentHash, String recordedHash,
                                       AuditEvent deposit, boolean alertCreated) {
        return new VersionCheck(
                version.id(), version.versionNumber(), version.locked(), version.validationStatus(),
                verdict, reason, currentHash, recordedHash,
                deposit == null ? null : deposit.getOccurredAt(),
                deposit == null ? null : deposit.getId(),
                alertCreated);
    }

    private static int countVerdict(List<VersionCheck> checks, Verdict verdict) {
        return (int) checks.stream().filter(c -> c.verdict() == verdict).count();
    }

    private static String extractHash(String eventData) {
        if (eventData == null) {
            return null;
        }
        Matcher matcher = HASH_PATTERN.matcher(eventData);
        return matcher.find() ? matcher.group(1).toLowerCase() : null;
    }

    private static String normalize(String hash) {
        return (hash == null || hash.isBlank()) ? null : hash.trim().toLowerCase();
    }
}