package zw.ac.msu.gmbdss.gui;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.security.AuditTrailService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class AuditTrailPanel extends JPanel {
    private final AuditTrailService audit;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Time", "User", "Role", "Action", "Outcome", "Details"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel integrity = new JLabel();

    AuditTrailPanel(AuditTrailService audit) {
        super(new BorderLayout(12, 12));
        this.audit = audit;
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel heading = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Tamper-Evident Security Audit Trail");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(GuiTheme.DARK_GREEN);
        heading.add(title, BorderLayout.WEST);
        heading.add(integrity, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(420);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton refresh = new JButton("Refresh and Verify Integrity");
        GuiTheme.primaryButton(refresh);
        refresh.addActionListener(event -> refresh());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(refresh);
        add(actions, BorderLayout.SOUTH);
        refresh();
    }

    private void refresh() {
        model.setRowCount(0);
        try {
            boolean valid = audit.verifyIntegrity();
            integrity.setText(valid ? "Integrity verified" : "INTEGRITY FAILURE");
            integrity.setForeground(valid ? GuiTheme.GOOD : GuiTheme.HIGH);
            if (!Files.isRegularFile(audit.auditFile()) || Files.size(audit.auditFile()) == 0) {
                return;
            }
            List<String[]> entries = new ArrayList<>();
            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setTrim(true)
                    .get();
            try (CSVParser parser = CSVParser.parse(
                    audit.auditFile(), StandardCharsets.UTF_8, format)) {
                for (CSVRecord row : parser) {
                    entries.add(new String[]{
                            row.get("timestamp"), row.get("username"), row.get("role"),
                            row.get("action"), row.get("outcome"), row.get("details")
                    });
                }
            }
            Collections.reverse(entries);
            entries.stream().limit(500).forEach(model::addRow);
        } catch (Exception exception) {
            integrity.setText("Audit read failed");
            integrity.setForeground(GuiTheme.HIGH);
            model.addRow(new Object[]{"", "", "", "READ", "ERROR", exception.getMessage()});
        }
    }
}
