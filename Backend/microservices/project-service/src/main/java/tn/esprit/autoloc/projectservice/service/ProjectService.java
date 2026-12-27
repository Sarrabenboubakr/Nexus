package tn.esprit.autoloc.projectservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.projectservice.entity.Project;
import tn.esprit.autoloc.projectservice.repository.MilestoneRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectMemberRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectParticipantRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectRepository;
import tn.esprit.autoloc.projectservice.client.OrganizationClient;
import tn.esprit.autoloc.projectservice.entity.ProjectMember;
import tn.esprit.autoloc.projectservice.event.ProjectEventPublisher;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import feign.FeignException;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository repo;
    private final MilestoneRepository milestoneRepo;
    private final ProjectMemberRepository memberRepo;
    private final ProjectParticipantRepository participantRepo;
    private final OrganizationClient organizationClient;
    private final ProjectEventPublisher projectEventPublisher;


    public Project create(Project p) {

        Map<String, Object> organization;

        try {
            organization = organizationClient.getOrganizationById(
                    p.getOrganizationId()
            );
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Impossible de créer le projet : organisation introuvable."
            );
        }

        String status = (String) organization.get("status");

        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Impossible de créer le projet : l'organisation n'est pas ACTIVE."
            );
        }

        p.setId(null);
        Project saved = repo.save(p);
        projectEventPublisher.publishProjectCreated(saved);
        return saved;
    }


    public List<Project> findAll() {
        return repo.findAll();
    }

    public List<Project> findByOrganizationId(UUID organizationId) {
        return repo.findByOrganizationId(organizationId);
    }

    public Project findById(Integer id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + id + " introuvable"));
    }

    private static final Set<String> FINISHED_STATUSES = Set.of(
            "COMPLETED", "FINISHED", "DONE", "TERMINE", "TERMINÉ", "CLOSED"
    );

    public Project update(Integer id, Project data) {
        Project p = findById(id);
        String previousStatus = p.getStatus();

        p.setOrganizationId(data.getOrganizationId());
        p.setName(data.getName());
        p.setDescription(data.getDescription());
        p.setStartDate(data.getStartDate());
        p.setEndDate(data.getEndDate());
        p.setStatus(data.getStatus());
        p.setPriority(data.getPriority());
        Project saved = repo.save(p);

        if (isFinishedStatus(saved.getStatus()) && !isSameStatus(previousStatus, saved.getStatus())) {
            projectEventPublisher.publishProjectCompleted(
                    saved,
                    previousStatus,
                    resolveRecipientUserIds(saved)
            );
        }
        return saved;
    }

    private boolean isFinishedStatus(String status) {
        return status != null && FINISHED_STATUSES.contains(status.trim().toUpperCase(Locale.ROOT));
    }

    private boolean isSameStatus(String previousStatus, String newStatus) {
        if (previousStatus == null || newStatus == null) {
            return false;
        }
        return previousStatus.trim().equalsIgnoreCase(newStatus.trim());
    }

    private List<String> resolveRecipientUserIds(Project project) {
        Set<String> recipients = new LinkedHashSet<>();
        if (project.getCreatedBy() != null) {
            recipients.add(String.valueOf(project.getCreatedBy()));
        }
        for (ProjectMember member : memberRepo.findByProjectId(project.getId())) {
            Integer userId = member.getUserId() != null ? member.getUserId() : member.getMemberId();
            if (userId != null) {
                recipients.add(String.valueOf(userId));
            }
        }
        return List.copyOf(recipients);
    }

    @Transactional
    public void delete(Integer id) {
        Project p = findById(id);
        milestoneRepo.deleteByProjectId(id);
        memberRepo.deleteByProjectId(id);
        participantRepo.deleteByProjectId(id);
        repo.delete(p);
    }
}