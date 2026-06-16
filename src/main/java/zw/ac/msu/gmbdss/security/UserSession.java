package zw.ac.msu.gmbdss.security;

import java.time.Instant;

public record UserSession(
        String sessionId,
        String username,
        UserRole role,
        Instant loginTime,
        boolean passwordChangeRequired) {
}
