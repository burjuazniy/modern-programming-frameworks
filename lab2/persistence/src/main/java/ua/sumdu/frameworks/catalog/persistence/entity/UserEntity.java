package ua.sumdu.frameworks.catalog.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(length = 254)
    private String email;

    /** A BCrypt hash; null for a user who cannot sign in. */
    @Column(length = 100)
    private String password;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "confirmation_hash", length = 64)
    private String confirmationHash;

    @Column(name = "confirmation_expires_at")
    private Instant confirmationExpiresAt;

    // Hibernate would map an enum to H2's own ENUM type; the migration keeps a portable VARCHAR with a CHECK.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private Role role;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CommentEntity> comments = new ArrayList<>();

    protected UserEntity() {
    }

    public UserEntity(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public void awaitConfirmation(String email, String codeHash, Instant expiresAt) {
        this.email = email;
        this.confirmationHash = codeHash;
        this.confirmationExpiresAt = expiresAt;
        this.enabled = false;
    }

    public void enable() {
        this.enabled = true;
        this.confirmationHash = null;
        this.confirmationExpiresAt = null;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }

    public String getPassword() {
        return password;
    }

    public User toUser() {
        return new User(id, username, role);
    }

    public Account toAccount() {
        return new Account(toUser(), password, enabled);
    }
}
