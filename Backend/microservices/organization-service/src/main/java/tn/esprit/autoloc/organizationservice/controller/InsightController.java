package tn.esprit.autoloc.organizationservice.controller;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.organizationservice.client.*;
import tn.esprit.autoloc.organizationservice.dto.*;
import tn.esprit.autoloc.organizationservice.model.Member;
import tn.esprit.autoloc.organizationservice.repository.MemberRepository;
import tn.esprit.autoloc.organizationservice.repository.OrganizationRepository;
import tools.jackson.databind.json.JsonMapper;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/organizations/{orgId}")
public class InsightController {

    private final MemberRepository members;
    private final OrganizationRepository organizations;
    private final UserDirectory users;
    private final DocumentClient documents;
    private final AuditClient audit;
    private final JsonMapper json;

    public InsightController(MemberRepository members, OrganizationRepository organizations,
                             UserDirectory users, DocumentClient documents,
                             AuditClient audit, JsonMapper json) {
        this.members = members;
        this.organizations = organizations;
        this.users = users;
        this.documents = documents;
        this.audit = audit;
        this.json = json;
    }

    // Synchrone 3 : User + Document
    @GetMapping("/members/{memberId}/document-access")
    public Map<String, Object> documentAccess(@PathVariable UUID orgId, @PathVariable UUID memberId) {
        Member member = members.findById(memberId)
                .filter(m -> orgId.equals(m.getOrganizationId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membre introuvable"));
        UUID userId = member.getUserId();

        List<String> uploaded = call(documents::documents).stream()
                .filter(d -> userId.equals(d.uploadedBy()))
                .map(DocumentDto::name)
                .toList();
        Map<String, Long> rights = call(documents::permissions).stream()
                .filter(p -> userId.equals(p.userId()))
                .collect(Collectors.groupingBy(PermissionDto::permissionType, Collectors.counting()));

        return Map.of(
                "member", fullName(userId),
                "uploadedDocuments", uploaded,
                "permissionsByType", rights,
                "safeToRemove", uploaded.isEmpty() && rights.isEmpty());
    }

    // Synchrone 4 : Audit + User
    @GetMapping("/activity-report")
    public Map<String, Object> activityReport(@PathVariable UUID orgId) {
        var organization = organizations.findById(orgId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organisation introuvable"));

        List<AuditEventDto> events = call(audit::events).stream()
                .filter(e -> orgId.toString().equals(e.organizationId()))
                .toList();
        Map<String, Long> eventsByType = events.stream()
                .collect(Collectors.groupingBy(AuditEventDto::eventType, Collectors.counting()));
        List<String> departed = events.stream()
                .filter(e -> "member.removed".equals(e.eventType()))
                .map(e -> json.readValue(e.eventData(), Map.class).get("userId").toString())
                .distinct()
                .map(id -> fullName(UUID.fromString(id)))
                .toList();

        return Map.of(
                "organization", organization.getName(),
                "currentMembers", members.findByOrganization_Id(orgId).size(),
                "eventsByType", eventsByType,
                "departedMembers", departed);
    }

    private String fullName(UUID userId) {
        return users.find(userId)
                .map(u -> u.firstName() + " " + u.lastName())
                .orElse("Compte introuvable");
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible");
        }
    }
}