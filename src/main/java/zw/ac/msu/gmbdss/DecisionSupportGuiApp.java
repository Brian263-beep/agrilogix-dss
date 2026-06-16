package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.gui.GmbDecisionSupportFrame;
import zw.ac.msu.gmbdss.gui.LoginDialog;
import zw.ac.msu.gmbdss.security.AuditTrailService;
import zw.ac.msu.gmbdss.security.AuthenticationService;
import zw.ac.msu.gmbdss.security.UserSession;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.JOptionPane;
import java.nio.file.Path;

public final class DecisionSupportGuiApp {
    private DecisionSupportGuiApp() {
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Swing's default look and feel remains available.
        }
        SwingUtilities.invokeLater(() -> {
            try {
                AuthenticationService authentication = new AuthenticationService(
                        Path.of(System.getProperty(
                                "gmb.security.file",
                                Path.of("runtime", "security", "users.properties").toString())));
                AuditTrailService audit = new AuditTrailService(
                        Path.of(System.getProperty(
                                "gmb.audit.file",
                                Path.of("runtime", "audit", "audit-trail.csv").toString())));
                UserSession session = new LoginDialog(null, authentication, audit).showLogin();
                if (session != null) {
                    new GmbDecisionSupportFrame(session, authentication, audit).setVisible(true);
                }
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "The secure application could not start.\n\n" + exception.getMessage(),
                        "AgriLogix DSS startup error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
