package tn.esprit.autoloc.collaborationservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.autoloc.collaborationservice.entity.Discussion;

import java.util.List;
import java.util.Optional;

public interface DiscussionRepository extends MongoRepository<Discussion, String> {
    List<Discussion> findByClosed(boolean closed);
    List<Discussion> findByProjectId(String projectId);
    List<Discussion> findByProjectIdAndClosedFalse(String projectId);
    List<Discussion> findByCreatedBy(String createdBy);
    Optional<Discussion> findByProjectId(String projectId);
    boolean existsByProjectId(String projectId);
}