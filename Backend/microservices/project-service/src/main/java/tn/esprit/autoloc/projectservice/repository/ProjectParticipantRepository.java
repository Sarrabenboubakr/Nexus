package tn.esprit.autoloc.projectservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.projectservice.entity.ProjectParticipant;

import java.util.List;
import java.util.UUID;

public interface ProjectParticipantRepository extends JpaRepository<ProjectParticipant, UUID> {

    List<ProjectParticipant> findByProjectId(UUID projectId);

    void deleteByProjectId(UUID projectId);
}