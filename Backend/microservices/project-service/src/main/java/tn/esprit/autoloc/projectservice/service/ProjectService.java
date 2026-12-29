package tn.esprit.autoloc.projectservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.projectservice.client.OrganizationClient;
import tn.esprit.autoloc.projectservice.client.TaskClient;
import tn.esprit.autoloc.projectservice.entity.Project;
import tn.esprit.autoloc.projectservice.messaging.ProjectEventPublisher;
import tn.esprit.autoloc.projectservice.repository.MilestoneRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectMemberRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectParticipantRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectRepository;
import tn.esprit.autoloc.projectservice.client.TaskDto;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository repo;
    private final MilestoneRepository milestoneRepo;
    private final ProjectMemberRepository memberRepo;
    private final ProjectParticipantRepository participantRepo;
    private final ProjectEventPublisher eventPublisher;
    private final OrganizationClient organizationClient;
    private final TaskClient taskClient;

    public Project create(Project p) {
        if (p.getOrganizationId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId est obligatoire");
        }
        try {
            organizationClient.checkExists(p.getOrganizationId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Organisation introuvable");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier l'organisation");
        }

        p.setId(null);
        Project saved = repo.save(p);
        String performedBy = saved.getCreatedBy() != null
                ? String.valueOf(saved.getCreatedBy())
                : "system";
        eventPublisher.projectCreated(saved.getId().longValue(), performedBy);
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

    public Project update(Integer id, Project data) {
        Project p = findById(id);
        boolean wasClosed = isClosedStatus(p.getStatus());
        boolean wasArchived = "ARCHIVED".equalsIgnoreCase(p.getStatus());
        boolean archiving = "ARCHIVED".equalsIgnoreCase(data.getStatus());

        // AJOUT : vérifier les tâches avant de clôturer
        if (!wasClosed && !archiving && isClosedStatus(data.getStatus())) {
            checkTasksDone(id);
        }

        p.setOrganizationId(data.getOrganizationId());
        p.setName(data.getName());
        p.setDescription(data.getDescription());
        p.setStartDate(data.getStartDate());
        p.setEndDate(data.getEndDate());
        p.setStatus(data.getStatus());
        p.setPriority(data.getPriority());
        Project saved = repo.save(p);

        if (!wasClosed && isClosedStatus(saved.getStatus())) {
            String performedBy = saved.getCreatedBy() != null
                    ? String.valueOf(saved.getCreatedBy())
                    : "system";
            eventPublisher.projectClosed(saved.getId().longValue(), performedBy);
        }
        if (!wasArchived && archiving) {
            String performedBy = saved.getCreatedBy() != null
                    ? String.valueOf(saved.getCreatedBy())
                    : "system";
            eventPublisher.projectArchived(saved.getId().longValue(), performedBy);
        }
        return saved;
    }

    @Transactional
    public Project updateProgress(Integer id, int validatedDocuments, int totalDocuments) {
        Project project = findById(id);
        int progress = totalDocuments <= 0 ? 0
                : Math.round(validatedDocuments * 100.0f / totalDocuments);
        project.setProgress(Math.max(0, Math.min(100, progress)));
        return repo.save(project);
    }

    private boolean isClosedStatus(String status) {
        if (status == null) {
            return false;
        }
        String normalized = status.trim();
        return "DONE".equalsIgnoreCase(normalized) || "COMPLETED".equalsIgnoreCase(normalized);
    }

    private void checkTasksDone(Integer projectId) {
        List<TaskDto> tasks;
        try {
            tasks = taskClient.findAll();
        } catch (FeignException e) {
            System.out.println("Erreur Task : " + e.status() + " " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier les tâches");
        }

        boolean unfinished = tasks.stream()
                .filter(t -> Objects.equals(t.projectId(), Long.valueOf(projectId)))
                .anyMatch(t -> !"DONE".equals(t.status()));

        if (unfinished) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Des tâches ne sont pas terminées");
        }
    }

    @Transactional
    public void delete(Integer id) {
        Project p = findById(id);
        eventPublisher.projectDeleted(id.longValue(), p.getCreatedBy() == null
                ? "system" : String.valueOf(p.getCreatedBy()));
        milestoneRepo.deleteByProjectId(id);
        memberRepo.deleteByProjectId(id);
        participantRepo.deleteByProjectId(id);
        repo.delete(p);
    }
}