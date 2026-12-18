package ua.sumdu.frameworks.catalog.persistence.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.sumdu.frameworks.catalog.persistence.entity.CommentEntity;

import java.util.List;
import java.util.Optional;

/**
 * The entity graph loads the book and the user in the same SELECT; with the LAZY relations alone
 * a list of N comments would cost N more queries.
 */
public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

    @EntityGraph(attributePaths = {"book", "user"})
    List<CommentEntity> findByBookIdOrderByCreatedAtDescIdDesc(Long bookId);

    @EntityGraph(attributePaths = {"book", "user"})
    List<CommentEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    @EntityGraph(attributePaths = {"book", "user"})
    Optional<CommentEntity> findWithBookAndUserById(Long id);
}
