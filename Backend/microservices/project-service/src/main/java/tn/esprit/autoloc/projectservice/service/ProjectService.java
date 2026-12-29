
package tn.esprit.autoloc.projectservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.autoloc.projectservice.client.OrganizationClient;
import tn.esprit.autoloc.projectservice.client.TaskClient;
import tn.esprit.autoloc.projectservice.client.TaskDto;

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

@Slf4j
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


    // ==========================================
    // CREATE PROJECT
    // ==========================================

    @Transactional
    public Project create(Project p) {

        if (p == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les données du projet sont obligatoires"
            );
        }

        if (p.getOrganizationId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "organizationId est obligatoire"
            );
        }

        // Vérifier l'existence de l'organisation
        try {

            organizationClient.checkExists(p.getOrganizationId());

        } catch (FeignException.NotFound e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Organisation introuvable"
            );

        } catch (FeignException e) {

            log.error("Erreur lors de la vérification de l'organisation", e);

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier l'organisation"
            );
        }

        // Génération automatique de l'identifiant
        p.setId(null);

        Project saved = repo.save(p);

        // Publier un seul événement de création
        eventPublisher.projectCreated(saved);

        log.info("Projet créé avec succès : id={}", saved.getId());

        String performedBy = saved.getCreatedBy() != null
                ? String.valueOf(saved.getCreatedBy())
                : "system";
        eventPublisher.projectCreated(saved.getId(), performedBy);
        return saved;
    }


    // ==========================================
    // GET ALL PROJECTS
    // ==========================================

    public List<Project> findAll() {

        return repo.findAll();
    }


    // ==========================================
    // GET PROJECTS BY ORGANIZATION
    // ==========================================

    public List<Project> findByOrganizationId(UUID organizationId) {

        if (organizationId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "organizationId est obligatoire"
            );
        }

        return repo.findByOrganizationId(organizationId);
    }


    // ==========================================
    // GET PROJECT BY ID
    // ==========================================

    public Project findById(Integer id) {

        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "L'identifiant du projet est obligatoire"
            );
        }

    public Project findById(UUID id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project " + id + " introuvable"
                )
        );
    }


    // ==========================================
    // UPDATE PROJECT
    // ==========================================

    @Transactional
    public Project update(Integer id, Project data) {

        if (data == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les données du projet sont obligatoires"
            );
        }

    public Project update(UUID id, Project data) {
        Project p = findById(id);

        boolean wasClosed = isClosedStatus(p.getStatus());

        // Vérifier les tâches avant la clôture du projet
        if (!wasClosed && isClosedStatus(data.getStatus())) {

            checkTasksDone(id);
        }

        // Vérifier la nouvelle organisation si elle change
        if (data.getOrganizationId() != null
                && !Objects.equals(
                p.getOrganizationId(),
                data.getOrganizationId()
        )) {

            try {

                organizationClient.checkExists(data.getOrganizationId());

            } catch (FeignException.NotFound e) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Organisation introuvable"
                );

            } catch (FeignException e) {

                log.error("Erreur lors de la vérification de l'organisation", e);

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Impossible de vérifier l'organisation"
                );
            }
        }

        // Mise à jour des informations
        if (data.getOrganizationId() != null) {
            p.setOrganizationId(data.getOrganizationId());
        }

        p.setName(data.getName());
        p.setDescription(data.getDescription());
        p.setStartDate(data.getStartDate());
        p.setEndDate(data.getEndDate());
        p.setStatus(data.getStatus());
        p.setPriority(data.getPriority());

        Project saved = repo.save(p);

        // Publier un événement uniquement lors de la première clôture
        if (!wasClosed && isClosedStatus(saved.getStatus())) {

            String performedBy = saved.getCreatedBy() != null
                    ? String.valueOf(saved.getCreatedBy())
                    : "system";

            eventPublisher.projectClosed(
                    saved.getId().longValue(),
                    performedBy
            );
            eventPublisher.projectClosed(saved.getId(), performedBy);
        }

        log.info("Projet mis à jour : id={}", saved.getId());

        return saved;
    }


    // ==========================================
    // CHECK PROJECT STATUS
    // ==========================================

    private boolean isClosedStatus(String status) {

        if (status == null) {
            return false;
        }

        String normalized = status.trim();

        return "DONE".equalsIgnoreCase(normalized)
                || "COMPLETED".equalsIgnoreCase(normalized);
    }


    // ==========================================
    // CHECK TASKS BEFORE CLOSING PROJECT
    // ==========================================

    private void checkTasksDone(Integer projectId) {

    private void checkTasksDone(UUID projectId) {
        List<TaskDto> tasks;

        try {

            tasks = taskClient.findAll();

        } catch (FeignException e) {

            log.error(
                    "Erreur lors de la récupération des tâches : {}",
                    e.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de vérifier les tâches"
            );
        }

        if (tasks == null) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Le service des tâches a retourné une réponse vide"
            );
        }

        boolean unfinished = tasks.stream()
                .filter(Objects::nonNull)
                .filter(t -> Objects.equals(
                        t.projectId(),
                        Long.valueOf(projectId)
                ))
                .anyMatch(t ->
                        !"DONE".equalsIgnoreCase(
                                t.status() == null ? "" : t.status().trim()
                        )
                );
                .filter(t -> Objects.equals(t.projectId(), projectId))
                .anyMatch(t -> !"DONE".equals(t.status()));

        if (unfinished) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Des tâches ne sont pas terminées"
            );
        }
    }


    // ==========================================
    // DELETE PROJECT
    // ==========================================

    @Transactional
    public void delete(Integer id) {

    public void delete(UUID id) {
        Project p = findById(id);

        // Supprimer les dépendances du projet
        milestoneRepo.deleteByProjectId(id);

        memberRepo.deleteByProjectId(id);

        participantRepo.deleteByProjectId(id);

        // Supprimer le projet
        repo.delete(p);

        log.info("Projet supprimé avec succès : id={}", id);
    }

}
