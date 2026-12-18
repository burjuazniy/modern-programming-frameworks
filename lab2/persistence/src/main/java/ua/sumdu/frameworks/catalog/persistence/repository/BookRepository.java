package ua.sumdu.frameworks.catalog.persistence.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.sumdu.frameworks.catalog.persistence.entity.BookEntity;

public interface BookRepository extends JpaRepository<BookEntity, Long> {

    // Spring Data escapes % and _ in the value of a Containing condition.
    Page<BookEntity> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
            String title, String author, Pageable pageable);
}
