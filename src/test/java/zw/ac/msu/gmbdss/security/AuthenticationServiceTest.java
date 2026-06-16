package zw.ac.msu.gmbdss.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void bootstrapsHashedAdministratorAndRequiresPasswordReplacement() throws Exception {
        AuthenticationService service = new AuthenticationService(
                temporaryDirectory.resolve("users.properties"));

        UserSession first = service.authenticate(
                AuthenticationService.DEFAULT_USERNAME,
                AuthenticationService.DEFAULT_PASSWORD.toCharArray());
        assertTrue(first.passwordChangeRequired());

        char[] replacement = "StrongerPass@42".toCharArray();
        service.changePassword(
                first,
                AuthenticationService.DEFAULT_PASSWORD.toCharArray(),
                replacement);
        UserSession updated = service.authenticate("admin", replacement);
        assertFalse(updated.passwordChangeRequired());
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("admin", "wrong-password".toCharArray()));
    }
}
