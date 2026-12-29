package tn.esprit.autoloc.taskservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.entity.TaskAssignment;

import java.util.List;
import java.util.UUID;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, UUID> {

    List<TaskAssignment> findByTaskIdAndStatusNot(UUID taskId, TaskAssignment.AssignmentStatus excludedStatus);

    boolean existsByTaskIdAndUserId(UUID taskId, String userId);

    boolean existsByTaskIdAndUserIdAndIdNot(UUID taskId, String userId, UUID id);

    @Query("""
            select coalesce(sum(a.task.estimatedHours), 0) from TaskAssignment a
            where a.userId = :userId and a.status <> :rejected
              and a.task.status <> :done and a.task.id <> :taskId
            """)
    long sumOpenHours(@Param("userId") String userId,
                      @Param("taskId") UUID taskId,
                      @Param("rejected") TaskAssignment.AssignmentStatus rejected,
                      @Param("done") Task.TaskStatus done);
}