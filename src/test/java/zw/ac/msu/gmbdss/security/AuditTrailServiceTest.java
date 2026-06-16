package zw.ac.msu.gmbdss.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditTrailServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void detectsChangesToTheHashChainedAuditFile() throws Exception {
        Path file = temporaryDirectory.resolve("audit.csv");
        AuditTrailService audit = new AuditTrailService(file);
        UserSession session = new UserSession(
                "session-1", "analyst", UserRole.ANALYST, Instant.now(), false);
        audit.record(session, "LOGIN", "SUCCESS", "Test login");
        audit.record(session, "DEMAND_FORECAST", "SUCCESS", "DPT-001 / FERT-AN50");
        assertTrue(audit.verifyIntegrity());

        String changed = Files.readString(file, StandardCharsets.UTF_8)
                .replace("Test login", "Changed login");
        Files.writeString(file, changed, StandardCharsets.UTF_8);
        assertFalse(audit.verifyIntegrity());
    }
}
