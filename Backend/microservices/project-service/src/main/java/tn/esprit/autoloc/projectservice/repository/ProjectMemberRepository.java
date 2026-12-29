package tn.esprit.autoloc.projectservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.projectservice.entity.ProjectMember;

import java.util.List;
import java.util.UUID;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {

    List<ProjectMember> findByProjectId(UUID projectId);

    void deleteByProjectId(UUID projectId);
}