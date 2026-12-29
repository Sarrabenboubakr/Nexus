package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.auditservice.entities.AuditLog;
import tn.esprit.autoloc.auditservice.repositories.AuditLogRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditChainService {

    private static final String GENESIS = "0".repeat(64);

    private final AuditLogRepository repository;

    public synchronized void append(AuditLog entry) {
        if (entry.getEventId() != null && repository.existsByEventId(entry.getEventId())) {
            return;
        }

        AuditLog last = repository.findFirstByChainIndexIsNotNullOrderByChainIndexDesc().orElse(null);

        entry.setId(UUID.randomUUID().toString());
        Instant when = entry.getCreatedAt() != null ? entry.getCreatedAt() : Instant.now();
        entry.setCreatedAt(when.truncatedTo(ChronoUnit.SECONDS));
        entry.setChainIndex(last == null ? 1L : last.getChainIndex() + 1);
        entry.setPreviousHash(last == null ? GENESIS : last.getCurrentHash());
        entry.setCurrentHash(computeHash(entry));
        repository.save(entry);
    }

    public String computeHash(AuditLog e) {
        StringBuilder content = new StringBuilder();
        String[] fields = {
                String.valueOf(e.getChainIndex()), e.getPreviousHash(), e.getId(),
                e.getEventId(), e.getUserId(), e.getOrganizationId(), e.getAction(),
                e.getEntityType(), e.getEntityId(), e.getDescription(),
                String.valueOf(e.getCreatedAt())
        };
        for (String field : fields) {
            if (field == null) {
                content.append("-1:");
            } else {
                content.append(field.length()).append(':').append(field);
            }
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(content.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponible", ex);
        }
    }
}