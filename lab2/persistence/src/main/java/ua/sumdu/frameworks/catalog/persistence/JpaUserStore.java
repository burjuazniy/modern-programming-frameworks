package ua.sumdu.frameworks.catalog.persistence;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;
import ua.sumdu.frameworks.catalog.persistence.entity.UserEntity;
import ua.sumdu.frameworks.catalog.persistence.repository.UserRepository;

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
    public User add(String username, Role role) {
        return users.save(new UserEntity(username, role)).toUser();
    }
}
