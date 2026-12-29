package tn.esprit.autoloc.auditservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.auditservice.client.*;
import tn.esprit.autoloc.auditservice.dto.ProjectGovernanceReport;
import tn.esprit.autoloc.auditservice.dto.ProjectGovernanceReport.TimelineEntry;
import tn.esprit.autoloc.auditservice.dto.ProjectGovernanceReport.Violation;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectGovernanceService {

    private static final Set<String> CLOSED = Set.of("COMPLETED", "DONE", "CLOSED", "TERMINE");

    private final ProjectClient projectClient;
    private final TaskClient taskClient;

    public ProjectGovernanceReport audit(UUID projectId) {
        // 1. Collecte dans project-service et task-service
        ProjectDto project = projectClient.getProject(projectId);
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable : " + projectId);
        }
        List<MilestoneDto> milestones = projectClient.listMilestones(projectId);
        List<TaskDto> tasks = taskClient.listTasks().stream()
                .filter(t -> Objects.equals(t.projectId(), projectId))
                .toList();
        Set<UUID> taskIds = tasks.stream().map(TaskDto::id).collect(Collectors.toSet());
        List<TaskAssignmentDto> assignments = taskClient.listAssignments().stream()
                .filter(a -> a.task() != null && taskIds.contains(a.task().id()))
                .toList();

        LocalDate today = LocalDate.now(ZoneId.of("Africa/Tunis"));
        List<TaskDto> openTasks = tasks.stream().filter(t -> !isClosed(t.status())).toList();
        List<Violation> violations = new ArrayList<>();

        // 2. Règles de gouvernance
        if (isClosed(project.status()) && !openTasks.isEmpty()) {
            violations.add(new Violation("CLOSED_WITH_OPEN_TASKS", "HIGH", 25,
                    "Projet terminé avec " + openTasks.size() + " tâche(s) encore ouverte(s)",
                    openTasks.stream().map(TaskDto::id).toList()));
        }

        for (TaskAssignmentDto a : assignments) {
            if (a.userId() != null && a.assignedBy() != null && a.userId().equals(a.assignedBy().toString())) {
                violations.add(new Violation("SELF_ASSIGNMENT", "HIGH", 15,
                        "L'utilisateur " + a.userId() + " s'est affecté lui-même (séparation des rôles)",
                        List.of(a.task().id())));
            }
        }

        for (MilestoneDto m : milestones) {
            if (!isClosed(m.status()) && m.dueDate() != null && m.dueDate().isBefore(today)) {
                violations.add(new Violation("MISSED_MILESTONE", "HIGH", 15,
                        "Jalon « " + m.name() + " » dépassé depuis le " + m.dueDate(),
                        List.of(m.id())));
            }
        }

        Set<UUID> assignedTaskIds = assignments.stream()
                .filter(a -> !"REJECTED".equalsIgnoreCase(a.status()))
                .map(a -> a.task().id())
                .collect(Collectors.toSet());

        for (TaskDto t : openTasks) {
            if (t.dueDate() != null && t.dueDate().isBefore(today)) {
                violations.add(new Violation("OVERDUE_TASK", "MEDIUM", 10,
                        "Tâche « " + t.title() + " » en retard depuis le " + t.dueDate(),
                        List.of(t.id())));
            }
            if (!assignedTaskIds.contains(t.id())) {
                violations.add(new Violation("UNASSIGNED_TASK", "MEDIUM", 5,
                        "Tâche « " + t.title() + " » sans responsable",
                        List.of(t.id())));
            }
        }

        // 3. Score et niveau
        int score = Math.max(0, 100 - violations.stream().mapToInt(Violation::penalty).sum());
        String level = score >= 80 ? "COMPLIANT" : score >= 50 ? "WARNING" : "NON_COMPLIANT";

        return new ProjectGovernanceReport(projectId, project.name(), project.status(), Instant.now(),
                score, level, tasks.size(), violations,
                timeline(project, milestones, tasks, assignments));
    }

    /** Chronologie du projet, triée par date. */
    private List<TimelineEntry> timeline(ProjectDto project, List<MilestoneDto> milestones,
                                         List<TaskDto> tasks, List<TaskAssignmentDto> assignments) {
        List<TimelineEntry> entries = new ArrayList<>();
        add(entries, project.startDate(), "PROJECT_START", "Début du projet");
        add(entries, project.endDate(), "PROJECT_END", "Fin prévue du projet");
        milestones.forEach(m -> add(entries, m.dueDate(), "MILESTONE_DUE", "Échéance du jalon « " + m.name() + " »"));
        for (TaskDto t : tasks) {
            if (t.createdAt() != null) {
                add(entries, t.createdAt().toLocalDate(), "TASK_CREATED", "Création de la tâche « " + t.title() + " »");
            }
            add(entries, t.dueDate(), "TASK_DUE", "Échéance de la tâche « " + t.title() + " »");
        }
        for (TaskAssignmentDto a : assignments) {
            if (a.assignedAt() != null) {
                add(entries, a.assignedAt().toLocalDate(), "TASK_ASSIGNED",
                        "Tâche " + a.task().id() + " affectée à l'utilisateur " + a.userId());
            }
        }
        entries.sort(Comparator.comparing(TimelineEntry::date));
        return entries;
    }

    private static void add(List<TimelineEntry> entries, LocalDate date, String type, String description) {
        if (date != null) {
            entries.add(new TimelineEntry(date, type, description));
        }
    }

    private static boolean isClosed(String status) {
        return status != null && CLOSED.contains(status.toUpperCase());
    }
}