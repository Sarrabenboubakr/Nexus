package tn.esprit.autoloc.organizationservice.controller;

import tn.esprit.autoloc.organizationservice.exception.BadRequestException;
import tn.esprit.autoloc.organizationservice.exception.NotFoundException;
import tn.esprit.autoloc.organizationservice.model.Partnership;
import tn.esprit.autoloc.organizationservice.repository.OrganizationRepository;
import tn.esprit.autoloc.organizationservice.repository.PartnershipRepository;
import tn.esprit.autoloc.organizationservice.messaging.OrganizationEvent;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.autoloc.organizationservice.repository.MemberRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/partnerships")
public class PartnershipController {

    private final PartnershipRepository partnershipRepository;
    private final OrganizationRepository organizationRepository;

    private final MemberRepository memberRepository;
    private final ApplicationEventPublisher events;

    public PartnershipController(PartnershipRepository partnershipRepository,
                                 OrganizationRepository organizationRepository,
                                 MemberRepository memberRepository,
                                 ApplicationEventPublisher events) {
        this.memberRepository = memberRepository;
        this.events = events;
        this.partnershipRepository = partnershipRepository;
        this.organizationRepository = organizationRepository;
    }

    @PostMapping
    public ResponseEntity<Partnership> invite(@Valid @RequestBody Partnership p) {
        if (p.getOrganizationId().equals(p.getPartnerOrganizationId())) {
            throw new BadRequestException("Une organisation ne peut pas s'inviter elle-meme");
        }
        if (!organizationRepository.existsById(p.getOrganizationId())
                || !organizationRepository.existsById(p.getPartnerOrganizationId())) {
            throw new NotFoundException("Organisation ou partenaire introuvable");
        }
        // Un partenariat rompu peut etre relance avec une nouvelle invitation
        Partnership existing = partnershipRepository
                .findByOrganizationIdOrPartnerOrganizationId(p.getOrganizationId(), p.getOrganizationId())
                .stream()
                .filter(x -> p.getPartnerOrganizationId().equals(x.getOrganizationId())
                        || p.getPartnerOrganizationId().equals(x.getPartnerOrganizationId()))
                .findFirst().orElse(null);
        if (existing != null && !"REVOKED".equals(existing.getStatus())) {
            throw new BadRequestException("Un partenariat existe deja entre ces deux organisations");
        }
        Partnership target = existing != null ? existing : p;
        if (existing == null) target.setId(null);
        target.setOrganizationId(p.getOrganizationId());
        target.setPartnerOrganizationId(p.getPartnerOrganizationId());
        target.setInvitedBy(p.getInvitedBy());
        target.setAcceptedAt(null);
        target.setStatus("PENDING");
        return ResponseEntity.status(HttpStatus.CREATED).body(partnershipRepository.save(target));
    }

    @GetMapping
    public List<Partnership> getAll() {
        return partnershipRepository.findAll();
    }

    @GetMapping("/{id}")
    public Partnership getById(@PathVariable UUID id) {
        return partnershipRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Partenariat introuvable : " + id));
    }

    @GetMapping("/organization/{orgId}")
    public List<Partnership> getByOrganization(@PathVariable UUID orgId) {
        return partnershipRepository.findByOrganizationIdOrPartnerOrganizationId(orgId, orgId);
    }

    @PatchMapping("/{id}/status")
    public Partnership updateStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        Partnership p = partnershipRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Partenariat introuvable : " + id));
        String status = body.get("status");
        String current = p.getStatus();
        boolean allowed = status != null && switch (current) {
            case "PENDING" -> status.equals("ACCEPTED") || status.equals("REJECTED");
            case "ACCEPTED" -> status.equals("SUSPENDED") || status.equals("REVOKED");
            case "SUSPENDED" -> status.equals("ACCEPTED") || status.equals("REVOKED");
            default -> false;
        };
        if (!allowed) {
            throw new BadRequestException("Transition interdite : " + current + " vers " + status);
        }
        p.setStatus(status);
        if ("PENDING".equals(current) && "ACCEPTED".equals(status)) p.setAcceptedAt(LocalDateTime.now());
        Partnership saved = partnershipRepository.save(p);

        if ("SUSPENDED".equals(status)) notify("partnership.suspended", saved);
        if ("REVOKED".equals(status)) notify("partnership.revoked", saved);
        if ("SUSPENDED".equals(current) && "ACCEPTED".equals(status)) notify("partnership.reactivated", saved);
        return saved;
    }

    private void notify(String type, Partnership p) {
        List<UUID> partnerUserIds = memberRepository.findByOrganization_Id(p.getPartnerOrganizationId())
                .stream().map(m -> m.getUserId()).toList();
        events.publishEvent(OrganizationEvent.of(type, Map.of(
                "partnershipId", p.getId(),
                "organizationId", p.getOrganizationId(),
                "partnerOrganizationId", p.getPartnerOrganizationId(),
                "partnerUserIds", partnerUserIds)));
    }

    @GetMapping("/active")
    public Map<String, Boolean> isActive(@RequestParam UUID orgA, @RequestParam UUID orgB) {
        boolean active = partnershipRepository.findByOrganizationIdOrPartnerOrganizationId(orgA, orgA)
                .stream()
                .anyMatch(p -> "ACCEPTED".equals(p.getStatus())
                        && ((p.getOrganizationId().equals(orgA) && p.getPartnerOrganizationId().equals(orgB))
                        || (p.getOrganizationId().equals(orgB) && p.getPartnerOrganizationId().equals(orgA))));
        return Map.of("active", active);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        Partnership p = partnershipRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Partenariat introuvable : " + id));
        if ("ACCEPTED".equals(p.getStatus()) || "SUSPENDED".equals(p.getStatus())) {
            notify("partnership.revoked", p);
        }
        partnershipRepository.delete(p);
        return ResponseEntity.noContent().build();
    }
}