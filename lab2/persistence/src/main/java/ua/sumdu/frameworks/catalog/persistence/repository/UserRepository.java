package ua.sumdu.frameworks.catalog.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.persistence.entity.UserEntity;

import java.time.Instant;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);

    boolean existsByRoleAndEnabledTrue(Role role);

    Optional<UserEntity> findByConfirmationHashAndConfirmationExpiresAtAfter(String hash, Instant now);

    // A bulk DELETE runs at once; deleting entities would wait for the flush, after the INSERT that reuses the username.
    @Modifying(clearAutomatically = true)
    @Query("delete from UserEntity u where u.enabled = false and u.confirmationExpiresAt <= :now")
    void deleteExpiredPending(Instant now);
}
