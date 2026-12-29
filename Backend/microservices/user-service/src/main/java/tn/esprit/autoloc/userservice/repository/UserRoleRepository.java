package tn.esprit.autoloc.userservice.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.userservice.model.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> { boolean existsByUserIdAndRoleId(UUID userId, UUID roleId); List<UserRole> findByUserId(UUID userId); List<UserRole> findByRoleId(UUID roleId); Optional<UserRole> findByUserIdAndRoleId(UUID userId, UUID roleId); }
