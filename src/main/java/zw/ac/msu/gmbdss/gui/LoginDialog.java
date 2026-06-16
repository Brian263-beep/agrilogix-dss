package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.security.AuditTrailService;
import zw.ac.msu.gmbdss.security.AuthenticationException;
import zw.ac.msu.gmbdss.security.AuthenticationService;
import zw.ac.msu.gmbdss.security.UserSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

public final class LoginDialog extends JDialog {
    private final AuthenticationService authentication;
    private final AuditTrailService audit;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private UserSession session;

    public LoginDialog(
            Frame owner,
            AuthenticationService authentication,
            AuditTrailService audit) {
        super(owner, "Sign in to AgriLogix DSS", Dialog.ModalityType.APPLICATION_MODAL);
        this.authentication = authentication;
        this.audit = audit;
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(500, 350);
        setResizable(false);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setBackground(GuiTheme.DARK_GREEN);
        heading.setBorder(BorderFactory.createEmptyBorder(22, 25, 22, 25));
        JLabel title = new JLabel("AgriLogix DSS");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 23));
        JLabel subtitle = new JLabel("Authorised staff access only");
        subtitle.setForeground(new Color(220, 234, 226));
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(25, 35, 15, 35));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(7, 7, 7, 7);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(new JLabel("Username"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.0;
        form.add(usernameField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weightx = 0.0;
        form.add(new JLabel("Password"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.0;
        form.add(passwordField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 2;
        JLabel note = new JLabel(
                "<html>First run: admin / ChangeMe@2026. You must replace this password after signing in.</html>");
        note.setForeground(GuiTheme.MUTED);
        form.add(note, constraints);
        add(form, BorderLayout.CENTER);

        JButton cancel = new JButton("Exit");
        JButton login = new JButton("Sign In");
        GuiTheme.secondaryButton(cancel);
        GuiTheme.primaryButton(login);
        cancel.addActionListener(event -> dispose());
        login.addActionListener(event -> signIn());
        passwordField.addActionListener(event -> signIn());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        actions.add(cancel);
        actions.add(login);
        add(actions, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(login);
    }

    public UserSession showLogin() {
        setVisible(true);
        return session;
    }

    private void signIn() {
        char[] password = passwordField.getPassword();
        String username = usernameField.getText();
        try {
            UserSession authenticated = authentication.authenticate(username, password);
            audit.record(authenticated, "LOGIN", "SUCCESS", "Interactive desktop login");
            if (authenticated.passwordChangeRequired()) {
                if (!changeInitialPassword(authenticated, password)) {
                    return;
                }
                authenticated = new UserSession(
                        authenticated.sessionId(), authenticated.username(), authenticated.role(),
                        authenticated.loginTime(), false);
            }
            session = authenticated;
            dispose();
        } catch (AuthenticationException exception) {
            audit.recordAnonymous(username, "LOGIN", "FAILURE", exception.getMessage());
            JOptionPane.showMessageDialog(
                    this, exception.getMessage(), "Sign-in failed", JOptionPane.ERROR_MESSAGE);
            passwordField.setText("");
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(
                    this, exception.getMessage(), "Security error", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private boolean changeInitialPassword(UserSession authenticated, char[] currentPassword) {
        JPasswordField replacement = new JPasswordField();
        JPasswordField confirmation = new JPasswordField();
        Object[] fields = {
                "A new password is required before continuing.",
                "New password:", replacement,
                "Confirm password:", confirmation,
                "Use at least 12 characters with uppercase, lowercase, a number, and a symbol."
        };
        int choice = JOptionPane.showConfirmDialog(
                this, fields, "Change temporary password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return false;
        }
        char[] first = replacement.getPassword();
        char[] second = confirmation.getPassword();
        try {
            if (!Arrays.equals(first, second)) {
                throw new AuthenticationException("The new passwords do not match.");
            }
            authentication.changePassword(authenticated, currentPassword, first);
            audit.record(authenticated, "PASSWORD_CHANGE", "SUCCESS", "Temporary password replaced");
            JOptionPane.showMessageDialog(
                    this, "Password changed successfully.", "Security", JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (Exception exception) {
            audit.record(authenticated, "PASSWORD_CHANGE", "FAILURE", exception.getMessage());
            JOptionPane.showMessageDialog(
                    this, exception.getMessage(), "Password not changed", JOptionPane.ERROR_MESSAGE);
            return false;
        } finally {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
    }
}
