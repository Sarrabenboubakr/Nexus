package tn.esprit.autoloc.organizationservice.controller;

import tn.esprit.autoloc.organizationservice.client.UserClient;
import tn.esprit.autoloc.organizationservice.exception.BadRequestException;
import tn.esprit.autoloc.organizationservice.exception.NotFoundException;
import tn.esprit.autoloc.organizationservice.model.Organization;
import tn.esprit.autoloc.organizationservice.model.Team;
import tn.esprit.autoloc.organizationservice.repository.OrganizationRepository;
import tn.esprit.autoloc.organizationservice.repository.TeamRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Transactional
public class TeamController {

    private final TeamRepository teamRepository;
    private final OrganizationRepository organizationRepository;
    private final UserClient userClient; // <-- AJOUT

    public TeamController(TeamRepository teamRepository,
                          OrganizationRepository organizationRepository,
                          UserClient userClient) { // <-- AJOUT
        this.teamRepository = teamRepository;
        this.organizationRepository = organizationRepository;
        this.userClient = userClient; // <-- AJOUT
    }

    @PostMapping("/organizations/{orgId}/teams")
    public ResponseEntity<Team> create(@PathVariable UUID orgId,
                                       @RequestParam UUID createdBy, // <-- AJOUT : ID de l'utilisateur qui crée l'équipe
                                       @Valid @RequestBody Team team) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException("Organisation introuvable : " + orgId));

        // 1. APPEL SYNCHRONE AU USER SERVICE (Vérification du créateur)
        try {
            userClient.getUserById(createdBy);
        } catch (Exception e) {
            throw new NotFoundException("L'utilisateur avec l'ID " + createdBy + " n'existe pas.");
        }

        team.setId(null);
        team.setOrganization(org);
        team.setCreatedBy(createdBy); // <-- On lie l'équipe à son créateur
        return ResponseEntity.status(HttpStatus.CREATED).body(teamRepository.save(team));
    }

    @GetMapping("/organizations/{orgId}/teams")
    @Transactional(readOnly = true)
    public List<Team> getByOrganization(@PathVariable UUID orgId) {
        if (!organizationRepository.existsById(orgId)) {
            throw new NotFoundException("Organisation introuvable : " + orgId);
        }
        return teamRepository.findByOrganization_Id(orgId);
    }

    @GetMapping("/teams/{id}")
    @Transactional(readOnly = true)
    public Team getById(@PathVariable UUID id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Equipe introuvable : " + id));
    }

    @PutMapping("/teams/{id}")
    public Team update(@PathVariable UUID id, @Valid @RequestBody Team data) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Equipe introuvable : " + id));
        team.setName(data.getName());
        team.setDescription(data.getDescription());
        return teamRepository.save(team);
    }

    @DeleteMapping("/teams/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!teamRepository.existsById(id)) {
            throw new NotFoundException("Equipe introuvable : " + id);
        }
        teamRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}