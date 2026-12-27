package tn.esprit.autoloc.projectservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.projectservice.entity.Project;
import tn.esprit.autoloc.projectservice.repository.MilestoneRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectMemberRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectParticipantRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectRepository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository repo;
    private final MilestoneRepository milestoneRepo;
    private final ProjectMemberRepository memberRepo;
    private final ProjectParticipantRepository participantRepo;
    private final RabbitTemplate rabbitTemplate;

    public Project create(Project p) {
        p.setId(null);
        Project saved = repo.save(p);
        publishCreated(saved);
        return saved;
    }

    private void publishCreated(Project p) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventId", UUID.randomUUID().toString());
        message.put("action", "PROJECT_CREATED");
        message.put("userId", p.getCreatedBy() == null ? null : p.getCreatedBy().toString());
        message.put("organizationId", p.getOrganizationId() == null ? null : p.getOrganizationId().toString());
        message.put("entityType", "PROJECT");
        message.put("entityId", p.getId().toString());
        message.put("description", "Projet créé : " + p.getName());
        message.put("occurredAt", Instant.now().toString());

        try {
            rabbitTemplate.convertAndSend("nexus.exchange", "project.created", message);
        } catch (AmqpException e) {
            log.error("Message project.created non envoyé pour le projet {}", p.getId(), e);
        }
    }

    public List<Project> findAll() {
        return repo.findAll();
    }

    public List<Project> findByOrganizationId(Integer organizationId) {
        return repo.findByOrganizationId(organizationId);
    }

    public Project findById(Integer id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + id + " introuvable"));
    }

    public Project update(Integer id, Project data) {
        Project p = findById(id);
        p.setOrganizationId(data.getOrganizationId());
        p.setName(data.getName());
        p.setDescription(data.getDescription());
        p.setStartDate(data.getStartDate());
        p.setEndDate(data.getEndDate());
        p.setStatus(data.getStatus());
        p.setPriority(data.getPriority());
        return repo.save(p);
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