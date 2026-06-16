package zw.ac.msu.gmbdss.security;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Append-only audit file whose entries form a SHA-256 hash chain.
 */
public final class AuditTrailService {
    private static final String GENESIS_HASH = "0".repeat(64);
    private static final String[] HEADERS = {
            "timestamp", "event_id", "session_id", "username", "role",
            "action", "outcome", "details", "previous_hash", "entry_hash"
    };
    private final Path auditFile;

    public AuditTrailService(Path auditFile) throws IOException {
        this.auditFile = auditFile.toAbsolutePath().normalize();
        Files.createDirectories(this.auditFile.getParent());
    }

    public synchronized void record(
            UserSession session,
            String action,
            String outcome,
            String details) {
        String sessionId = session == null ? "-" : session.sessionId();
        String username = session == null ? "anonymous" : session.username();
        String role = session == null ? "-" : session.role().name();
        record(sessionId, username, role, action, outcome, details);
    }

    public synchronized void recordAnonymous(
            String username,
            String action,
            String outcome,
            String details) {
        record("-", safe(username), "-", action, outcome, details);
    }

    public synchronized boolean verifyIntegrity() throws IOException {
        if (!Files.isRegularFile(auditFile) || Files.size(auditFile) == 0) {
            return true;
        }
        String expectedPrevious = GENESIS_HASH;
        try (CSVParser parser = CSVParser.parse(
                auditFile,
                StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            for (CSVRecord row : parser) {
                if (!expectedPrevious.equals(row.get("previous_hash"))) {
                    return false;
                }
                String payload = payload(
                        row.get("timestamp"), row.get("event_id"), row.get("session_id"),
                        row.get("username"), row.get("role"), row.get("action"),
                        row.get("outcome"), row.get("details"), row.get("previous_hash"));
                String calculated = sha256(payload);
                if (!calculated.equals(row.get("entry_hash"))) {
                    return false;
                }
                expectedPrevious = calculated;
            }
        }
        return true;
    }

    public Path auditFile() {
        return auditFile;
    }

    private void record(
            String sessionId,
            String username,
            String role,
            String action,
            String outcome,
            String details) {
        try {
            String previousHash = lastHash();
            String timestamp = Instant.now().toString();
            String eventId = UUID.randomUUID().toString();
            String cleanDetails = safe(details);
            String payload = payload(
                    timestamp, eventId, sessionId, safe(username), role,
                    safe(action), safe(outcome), cleanDetails, previousHash);
            String entryHash = sha256(payload);
            boolean existing = Files.isRegularFile(auditFile) && Files.size(auditFile) > 0;
            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader(existing ? null : HEADERS)
                    .get();
            try (CSVPrinter printer = new CSVPrinter(
                    Files.newBufferedWriter(
                            auditFile,
                            StandardCharsets.UTF_8,
                            java.nio.file.StandardOpenOption.CREATE,
                            java.nio.file.StandardOpenOption.APPEND),
                    format)) {
                printer.printRecord(
                        timestamp, eventId, sessionId, safe(username), role,
                        safe(action), safe(outcome), cleanDetails, previousHash, entryHash);
            }
        } catch (Exception exception) {
            System.err.println("Audit trail write failed: " + exception.getMessage());
        }
    }

    private String lastHash() throws IOException {
        if (!Files.isRegularFile(auditFile) || Files.size(auditFile) == 0) {
            return GENESIS_HASH;
        }
        String last = GENESIS_HASH;
        try (CSVParser parser = CSVParser.parse(
                auditFile,
                StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            for (CSVRecord row : parser) {
                last = row.get("entry_hash");
            }
        }
        return last;
    }

    private String payload(String... values) {
        return String.join("|", values);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private String safe(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[\\r\\n]+", " ").trim();
    }
}
