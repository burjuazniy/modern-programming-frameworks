package ua.sumdu.frameworks.catalog.core.service;

import jakarta.transaction.Transactional;
import ua.sumdu.frameworks.catalog.core.error.UsernameTakenException;
import ua.sumdu.frameworks.catalog.core.error.ValidationException;
import ua.sumdu.frameworks.catalog.core.model.Account;
import ua.sumdu.frameworks.catalog.core.model.Role;
import ua.sumdu.frameworks.catalog.core.model.User;
import ua.sumdu.frameworks.catalog.core.port.ConfirmationPort;
import ua.sumdu.frameworks.catalog.core.port.PasswordHashPort;
import ua.sumdu.frameworks.catalog.core.port.UserRepositoryPort;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/** Registration and sign-in data. Open to guests, so no method here may grant a role chosen by the caller's input. */
@Transactional
public class AccountService {

    public static final int MAX_USERNAME = 64;
    public static final int MAX_EMAIL = 254;
    public static final int MIN_PASSWORD = 8;
    /** BCrypt takes no more; a Cyrillic letter is two bytes. */
    public static final int MAX_PASSWORD_BYTES = 72;
    public static final Duration CODE_LIFETIME = Duration.ofHours(24);

    private final UserRepositoryPort users;
    private final PasswordHashPort passwords;
    private final ConfirmationPort confirmations;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public AccountService(UserRepositoryPort users, PasswordHashPort passwords, ConfirmationPort confirmations,
                          Clock clock) {
        this.users = users;
        this.passwords = passwords;
        this.confirmations = confirmations;
        this.clock = clock;
    }

    public Optional<Account> findAccount(String username) {
        return users.findAccount(username);
    }

    /** The letter is sent inside the transaction: when it fails, the new user is rolled back. */
    public User register(String username, String email, String password) {
        String name = Rules.required("username", username, MAX_USERNAME);
        String address = Rules.required("email", email, MAX_EMAIL);
        checkPassword(password);
        users.deleteExpiredPending(clock.instant());
        if (users.findByUsername(name).isPresent()) {
            throw new UsernameTakenException(name);
        }
        String code = newCode();
        User user = users.addPending(name, address, passwords.hash(password), sha256(code),
                clock.instant().plus(CODE_LIFETIME));
        confirmations.send(name, address, code);
        return user;
    }

    /** Works once per code; empty when the code is unknown, used or expired. */
    public Optional<User> confirm(String code) {
        return users.enable(sha256(code), clock.instant());
    }

    public boolean hasAdmin() {
        return users.existsEnabled(Role.ADMIN);
    }

    /** For the first start only: called with values from the server's own settings, never from a request. */
    public User addFirstAdmin(String username, String password) {
        if (hasAdmin()) {
            throw new IllegalStateException("There is already an administrator");
        }
        String name = Rules.required("username", username, MAX_USERNAME);
        checkPassword(password);
        if (users.findByUsername(name).isPresent()) {
            throw new UsernameTakenException(name);
        }
        return users.addEnabled(name, passwords.hash(password), Role.ADMIN);
    }

    public static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES;
    }

    private static void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new ValidationException("password must be at least " + MIN_PASSWORD + " characters");
        }
        if (!fitsBcrypt(password)) {
            throw new ValidationException("password must be at most " + MAX_PASSWORD_BYTES + " bytes");
        }
    }

    private String newCode() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // The database keeps only the hash, so a leaked copy of it cannot confirm anyone's account.
    // The code is 256 random bits, so a fast hash without salt is enough.
    private static String sha256(String code) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
