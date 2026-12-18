package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.frameworks.catalog.core.error.UsernameTakenException;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;
import ua.sumdu.frameworks.catalog.persistence.entity.UserEntity;
import ua.sumdu.frameworks.catalog.persistence.repository.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class JpaUserStore implements UserRepositoryPort {

    private final UserRepository users;

    public JpaUserStore(UserRepository users) {
        this.users = users;
    }

    @Override
    public List<User> findAll() {
        return users.findAll(Sort.by(Sort.Order.by("username").ignoreCase())).stream().map(UserEntity::toUser).toList();
    }

    @Override
    public Optional<User> findById(long id) {
        return users.findById(id).map(UserEntity::toUser);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.findByUsername(username).map(UserEntity::toUser);
    }

    @Override
    public Optional<Account> findAccount(String username) {
        return users.findByUsername(username).filter(u -> u.getPassword() != null).map(UserEntity::toAccount);
    }

    @Override
    public boolean existsEnabled(Role role) {
        return users.existsByRoleAndEnabledTrue(role);
    }

    @Override
    public User addEnabled(String username, String passwordHash, Role role) {
        UserEntity user = new UserEntity(username, passwordHash, role);
        user.enable();
        return users.save(user).toUser();
    }

    @Override
    public User addPending(String username, String email, String passwordHash, String codeHash, Instant expiresAt) {
        UserEntity user = new UserEntity(username, passwordHash, Role.USER);
        user.awaitConfirmation(email, codeHash, expiresAt);
        try {
            return users.saveAndFlush(user).toUser();
        } catch (DataIntegrityViolationException e) {
            // Two registrations at once both passed the check in AccountService.
            throw new UsernameTakenException(username);
        }
    }

    @Override
    public Optional<User> enable(String codeHash, Instant now) {
        return users.findByConfirmationHashAndConfirmationExpiresAtAfter(codeHash, now).map(user -> {
            user.enable();
            return user.toUser();
        });
    }

    @Override
    public void deleteExpiredPending(Instant now) {
        users.deleteExpiredPending(now);
    }
}
