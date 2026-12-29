package tn.esprit.autoloc.taskservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.taskservice.entity.TaskReviewHistory;

import java.util.List;
import java.util.UUID;

public interface TaskReviewHistoryRepository extends JpaRepository<TaskReviewHistory, UUID> {
    boolean existsByReviewId(UUID reviewId);
    List<TaskReviewHistory> findByTaskIdOrderByCreatedAtDesc(Long taskId);
}