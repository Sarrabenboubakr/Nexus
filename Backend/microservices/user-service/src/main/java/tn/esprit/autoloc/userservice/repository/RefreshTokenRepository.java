package tn.esprit.autoloc.userservice.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.userservice.model.RefreshToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
 List<RefreshToken> findByUserId(UUID userId);
 Optional<RefreshToken> findByTokenHash(String tokenHash);
 @Modifying @Query("update RefreshToken t set t.revokedAt = :now where t.user.id = :userId and t.revokedAt is null") int revokeAllForUser(@Param("userId") UUID userId, @Param("now") LocalDateTime now);
 @Modifying @Query("delete from RefreshToken t where t.expiresAt <= :now") int deleteExpired(@Param("now") LocalDateTime now);
}
