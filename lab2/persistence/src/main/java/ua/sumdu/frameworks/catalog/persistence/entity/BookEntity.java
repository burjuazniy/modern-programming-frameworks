package ua.sumdu.frameworks.catalog.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import ua.sumdu.frameworks.catalog.core.model.Book;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "books")
public class BookEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 200)
    private String author;

    @Column(name = "published_year", nullable = false)
    private int year;

    // CommentEntity.book owns the relation. Removing a book removes its comments through this list,
    // so the database needs no ON DELETE CASCADE.
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CommentEntity> comments = new ArrayList<>();

    protected BookEntity() {
    }

    public BookEntity(String title, String author, int year) {
        this.title = title;
        this.author = author;
        this.year = year;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getYear() {
        return year;
    }

    public void update(String title, String author, int year) {
        this.title = title;
        this.author = author;
        this.year = year;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }

    public Book toBook() {
        return new Book(id, title, author, year);
    }
}
