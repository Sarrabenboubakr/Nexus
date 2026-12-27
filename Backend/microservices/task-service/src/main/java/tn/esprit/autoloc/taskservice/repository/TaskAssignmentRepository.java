package tn.esprit.autoloc.taskservice.repository;

import tn.esprit.autoloc.taskservice.entity.TaskAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, Long> {

    List<TaskAssignment> findByTaskIdAndStatusNot(Long taskId, TaskAssignment.AssignmentStatus excludedStatus);
}