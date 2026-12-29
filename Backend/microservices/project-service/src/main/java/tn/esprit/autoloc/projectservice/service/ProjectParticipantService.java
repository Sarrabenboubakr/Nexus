package tn.esprit.autoloc.projectservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.projectservice.entity.ProjectParticipant;
import tn.esprit.autoloc.projectservice.repository.ProjectParticipantRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectParticipantService {

    private final ProjectParticipantRepository repo;
    private final ProjectService projectService;

    public ProjectParticipant create(UUID projectId, ProjectParticipant p) {
        p.setId(null);
        p.setProject(projectService.findById(projectId));
        return repo.save(p);
    }

    public List<ProjectParticipant> findByProject(UUID projectId) {
        projectService.findById(projectId);
        return repo.findByProjectId(projectId);
    }

    public ProjectParticipant findById(UUID id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant " + id + " introuvable"));
    }

    public ProjectParticipant update(UUID id, ProjectParticipant data) {
        ProjectParticipant p = findById(id);
        p.setOrganizationId(data.getOrganizationId());
        p.setPartnershipId(data.getPartnershipId());
        p.setStatus(data.getStatus());
        p.setJoinedAt(data.getJoinedAt());
        return repo.save(p);
    }

    public void delete(UUID id) {
        repo.delete(findById(id));
    }
}