package zw.ac.msu.gmbdss.security;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Properties;

public final class AuthenticationService {
    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "ChangeMe@2026";
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final Path accountFile;
    private final PasswordHasher hasher = new PasswordHasher();
    private final SecureRandom random = new SecureRandom();

    public AuthenticationService(Path accountFile) throws IOException {
        this.accountFile = accountFile.toAbsolutePath().normalize();
        bootstrapIfMissing();
    }

    public synchronized UserSession authenticate(String username, char[] password)
            throws IOException, AuthenticationException {
        String normalized = normalizeUsername(username);
        Properties account = load();
        String prefix = "user." + normalized + ".";
        Instant lockedUntil = instant(account.getProperty(prefix + "lockedUntil"));
        if (lockedUntil != null && Instant.now().isBefore(lockedUntil)) {
            throw new AuthenticationException("Account is temporarily locked. Try again later.");
        }

        boolean usernameMatches = account.containsKey(prefix + "hash");
        boolean passwordMatches = usernameMatches && hasher.verify(
                password,
                account.getProperty(prefix + "salt"),
                account.getProperty(prefix + "hash"),
                Integer.parseInt(account.getProperty(prefix + "iterations")));
        if (!usernameMatches) {
            fakeVerification(password);
        }
        if (!passwordMatches) {
            int failures = Integer.parseInt(account.getProperty(prefix + "failures", "0")) + 1;
            account.setProperty(prefix + "failures", Integer.toString(failures));
            if (failures >= MAX_FAILURES) {
                account.setProperty(
                        prefix + "lockedUntil",
                        Long.toString(Instant.now().plus(LOCK_DURATION).toEpochMilli()));
            }
            save(account);
            throw new AuthenticationException(
                    failures >= MAX_FAILURES
                            ? "Too many failed attempts. Account is locked for 15 minutes."
                            : "Invalid username or password.");
        }

        account.setProperty(prefix + "failures", "0");
        account.setProperty(prefix + "lockedUntil", "0");
        save(account);
        return new UserSession(
                randomSessionId(),
                normalized,
                UserRole.valueOf(account.getProperty(prefix + "role")),
                Instant.now(),
                Boolean.parseBoolean(account.getProperty(prefix + "mustChange", "false")));
    }

    public synchronized void changePassword(
            UserSession session,
            char[] currentPassword,
            char[] newPassword) throws IOException, AuthenticationException {
        if (session == null) {
            throw new AuthenticationException("An authenticated session is required.");
        }
        validatePassword(newPassword);
        Properties account = load();
        String prefix = "user." + session.username() + ".";
        if (!account.containsKey(prefix + "hash")
                || !hasher.verify(
                        currentPassword,
                        account.getProperty(prefix + "salt"),
                        account.getProperty(prefix + "hash"),
                        Integer.parseInt(account.getProperty(prefix + "iterations")))) {
            throw new AuthenticationException("The current password is incorrect.");
        }
        if (Arrays.equals(currentPassword, newPassword)) {
            throw new AuthenticationException("The new password must differ from the current password.");
        }
        PasswordHasher.PasswordHash hash = hasher.hash(newPassword);
        account.setProperty(prefix + "salt", hash.saltBase64());
        account.setProperty(prefix + "hash", hash.hashBase64());
        account.setProperty(prefix + "iterations", Integer.toString(PasswordHasher.ITERATIONS));
        account.setProperty(prefix + "mustChange", "false");
        account.setProperty(prefix + "failures", "0");
        account.setProperty(prefix + "lockedUntil", "0");
        save(account);
    }

    private void bootstrapIfMissing() throws IOException {
        if (Files.isRegularFile(accountFile) && Files.size(accountFile) > 0) {
            return;
        }
        Files.createDirectories(accountFile.getParent());
        PasswordHasher.PasswordHash hash = hasher.hash(DEFAULT_PASSWORD.toCharArray());
        Properties account = new Properties();
        String prefix = "user." + DEFAULT_USERNAME + ".";
        account.setProperty(prefix + "role", UserRole.ADMINISTRATOR.name());
        account.setProperty(prefix + "salt", hash.saltBase64());
        account.setProperty(prefix + "hash", hash.hashBase64());
        account.setProperty(prefix + "iterations", Integer.toString(PasswordHasher.ITERATIONS));
        account.setProperty(prefix + "failures", "0");
        account.setProperty(prefix + "lockedUntil", "0");
        account.setProperty(prefix + "mustChange", "true");
        save(account);
    }

    private Properties load() throws IOException {
        Properties account = new Properties();
        try (Reader reader = Files.newBufferedReader(accountFile, StandardCharsets.UTF_8)) {
            account.load(reader);
        }
        return account;
    }

    private void save(Properties account) throws IOException {
        Files.createDirectories(accountFile.getParent());
        try (Writer writer = Files.newBufferedWriter(accountFile, StandardCharsets.UTF_8)) {
            account.store(writer, "AgriLogix DSS secured account store");
        }
    }

    private void validatePassword(char[] password) throws AuthenticationException {
        if (password == null || password.length < 12) {
            throw new AuthenticationException("Password must contain at least 12 characters.");
        }
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean symbol = false;
        for (char character : password) {
            upper |= Character.isUpperCase(character);
            lower |= Character.isLowerCase(character);
            digit |= Character.isDigit(character);
            symbol |= !Character.isLetterOrDigit(character);
        }
        if (!(upper && lower && digit && symbol)) {
            throw new AuthenticationException(
                    "Password must include uppercase, lowercase, number, and symbol characters.");
        }
    }

    private void fakeVerification(char[] password) {
        PasswordHasher.PasswordHash fake = hasher.hash("TimingProtection@42".toCharArray());
        hasher.verify(password, fake.saltBase64(), fake.hashBase64(), PasswordHasher.ITERATIONS);
    }

    private String normalizeUsername(String username) throws AuthenticationException {
        if (username == null || username.isBlank()) {
            throw new AuthenticationException("Username is required.");
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private Instant instant(String value) {
        if (value == null || value.isBlank() || "0".equals(value)) {
            return null;
        }
        try {
            return Instant.ofEpochMilli(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return Instant.parse(value);
        }
    }

    private String randomSessionId() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
