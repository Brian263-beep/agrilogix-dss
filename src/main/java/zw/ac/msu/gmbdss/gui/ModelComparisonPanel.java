package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.evaluation.ModelDecision;
import zw.ac.msu.gmbdss.evaluation.ModelEvaluationReport;
import zw.ac.msu.gmbdss.evaluation.ModelEvaluationService;
import zw.ac.msu.gmbdss.security.RoleAccessPolicy;
import zw.ac.msu.gmbdss.security.UserRole;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class ModelComparisonPanel extends JPanel {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final JButton loadButton = new JButton("Load Model Comparison");
    private final JButton exportButton = new JButton("Export Comparison Report");

    private final JLabel summaryLabel = new JLabel("Load the comparison to review baseline versus trained model performance.");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{
                    "Objective",
                    "Algorithm",
                    "Task",
                    "Decision",
                    "Metric",
                    "Baseline",
                    "Model",
                    "Improved"
            },
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(tableModel);
    private final JTextArea detailsArea = new JTextArea();

    private List<ModelDecision> currentDecisions = List.of();
    private boolean roleCanViewComparison = true;
    private boolean roleCanExportComparison = true;

    ModelComparisonPanel() {
        super(new BorderLayout(16, 16));

        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        add(createHeader(), BorderLayout.NORTH);
        add(createCentre(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        loadButton.addActionListener(event -> loadComparison());
        exportButton.addActionListener(event -> exportComparisonReport());
        exportButton.setEnabled(false);
    }

    void applyRoleAccess(UserRole role) {
        roleCanViewComparison = RoleAccessPolicy.canViewModelComparison(role);
        roleCanExportComparison = RoleAccessPolicy.canExportModelComparison(role);

        loadButton.setToolTipText(roleCanViewComparison
                ? "Load the model comparison report."
                : "Your role cannot view model comparison.");

        exportButton.setToolTipText(roleCanExportComparison
                ? "Export the model comparison report."
                : "Your role is read-only. Model comparison export is restricted.");

        loadButton.setEnabled(roleCanViewComparison);
        exportButton.setEnabled(roleCanExportComparison && !currentDecisions.isEmpty());
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));

        JPanel titlePanel = new JPanel(new BorderLayout(0, 4));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Model Comparison");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(GuiTheme.DARK_GREEN);

        JLabel subtitle = new JLabel(
                "Compares baseline results against LSTM and Random Forest model performance.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(GuiTheme.MUTED);

        titlePanel.add(title, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.SOUTH);

        JPanel actions = new JPanel();
        actions.setOpaque(false);

        GuiTheme.primaryButton(loadButton);
        GuiTheme.secondaryButton(exportButton);

        actions.add(loadButton);
        actions.add(exportButton);

        header.add(titlePanel, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);

        return header;
    }

    private JPanel createCentre() {
        JPanel centre = new JPanel(new BorderLayout(12, 12));

        GuiTheme.card(table);
        table.setRowHeight(28);
        table.getTableHeader().setReorderingAllowed(false);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(1000, 330));

        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        detailsArea.setText("""
                No comparison loaded yet.

                Click "Load Model Comparison" to read the saved model evaluation reports.

                This screen needs the local reports and trained model files to exist.
                If they are missing, run the training and evaluation apps first.
                """);

        JScrollPane detailsScroll = new JScrollPane(detailsArea);
        detailsScroll.setPreferredSize(new Dimension(1000, 230));

        centre.add(tableScroll, BorderLayout.CENTER);
        centre.add(detailsScroll, BorderLayout.SOUTH);

        return centre;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new GridLayout(1, 1));
        GuiTheme.card(footer);

        summaryLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        summaryLabel.setForeground(GuiTheme.MUTED);

        footer.add(summaryLabel);

        return footer;
    }

    private void loadComparison() {
        if (!roleCanViewComparison) {
            JOptionPane.showMessageDialog(
                    this,
                    "Your role does not allow viewing model comparison.",
                    "Access restricted",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        setButtonsEnabled(false);
        summaryLabel.setText("Loading model comparison from saved reports...");

        new SwingWorker<List<ModelDecision>, Void>() {
            @Override
            protected List<ModelDecision> doInBackground() throws Exception {
                return new ModelEvaluationService().evaluateAll();
            }

            @Override
            protected void done() {
                try {
                    currentDecisions = get();
                    updateTable(currentDecisions);
                    updateDetails(currentDecisions);
                    updateSummary(currentDecisions);

                    exportButton.setEnabled(roleCanExportComparison && !currentDecisions.isEmpty());
                    summaryLabel.setForeground(GuiTheme.GOOD);

                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    showLoadError(cause);
                } finally {
                    loadButton.setEnabled(roleCanViewComparison);
                }
            }
        }.execute();
    }

    private void updateTable(List<ModelDecision> decisions) {
        tableModel.setRowCount(0);

        for (ModelDecision decision : decisions) {
            for (ModelDecision.MetricComparison comparison : decision.comparisons()) {
                tableModel.addRow(new Object[]{
                        decision.objective(),
                        decision.algorithm(),
                        decision.taskType(),
                        decision.status(),
                        comparison.metric(),
                        formatMetric(comparison.baseline()),
                        formatMetric(comparison.model()),
                        comparison.improved() ? "YES" : "NO"
                });
            }
        }
    }

    private void updateDetails(List<ModelDecision> decisions) {
        StringBuilder text = new StringBuilder();

        text.append("AGRILOGIX DSS MODEL COMPARISON\n");
        text.append("Generated: ").append(TIME.format(Instant.now())).append("\n\n");

        for (ModelDecision decision : decisions) {
            text.append(decision.objective().toUpperCase()).append("\n");
            text.append("- Algorithm: ").append(decision.algorithm()).append("\n");
            text.append("- Task type: ").append(decision.taskType()).append("\n");
            text.append("- Decision: ").append(decision.status()).append("\n");
            text.append("- Model file: ").append(decision.modelPath().getFileName()).append("\n");
            text.append("- Model size: ").append(String.format("%,d bytes", decision.modelSizeBytes())).append("\n");
            text.append("- Evidence: ").append(decision.evidence()).append("\n");
            text.append("- Limitation: ").append(decision.limitation()).append("\n");
            text.append("- Recommendation: ").append(decision.recommendation()).append("\n\n");

            text.append("Metric comparison:\n");

            for (ModelDecision.MetricComparison comparison : decision.comparisons()) {
                text.append("  ")
                        .append(comparison.metric())
                        .append(": baseline ")
                        .append(formatMetric(comparison.baseline()))
                        .append(" | model ")
                        .append(formatMetric(comparison.model()))
                        .append(" | ")
                        .append(comparison.improved() ? "improved" : "not improved")
                        .append("\n");
            }

            text.append("\n------------------------------------------------------------\n\n");
        }

        detailsArea.setText(text.toString());
        detailsArea.setCaretPosition(0);
    }

    private void updateSummary(List<ModelDecision> decisions) {
        long selected = decisions.stream()
                .filter(decision -> "SELECTED".equals(decision.status()))
                .count();

        long review = decisions.size() - selected;

        summaryLabel.setText(String.format(
                "Comparison loaded successfully. Selected models: %d. Models needing review or pilot handling: %d.",
                selected,
                review));
    }

    private void exportComparisonReport() {
        if (!roleCanExportComparison) {
            JOptionPane.showMessageDialog(
                    this,
                    "Your role does not allow exporting model comparison reports.",
                    "Access restricted",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (currentDecisions.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please load the model comparison first.",
                    "No comparison available",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        try {
            Path reportsDirectory = Path.of("reports").toAbsolutePath().normalize();

            new ModelEvaluationReport().save(currentDecisions, reportsDirectory);

            JOptionPane.showMessageDialog(
                    this,
                    "Model comparison report exported successfully to:\n\n"
                            + reportsDirectory.resolve("stage_08_model_selection_register.csv")
                            + "\n"
                            + reportsDirectory.resolve("stage_08_final_model_evaluation.md"),
                    "Comparison report exported",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "The model comparison report could not be exported.\n\n" + exception.getMessage(),
                    "Export error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showLoadError(Throwable cause) {
        currentDecisions = List.of();
        tableModel.setRowCount(0);
        exportButton.setEnabled(false);

        summaryLabel.setForeground(GuiTheme.HIGH);
        summaryLabel.setText("Model comparison could not be loaded.");

        detailsArea.setText("""
                Model comparison could not be loaded.

                The most likely reason is that one or more required local files are missing.

                Required report files:
                - reports/stage_04_baseline_metrics.csv
                - reports/stage_05_hotspot_final_metrics.csv
                - reports/stage_06_lstm_final_metrics.csv
                - reports/stage_07_efficiency_final_metrics.csv

                Required model files:
                - models/input_demand_lstm.zip
                - models/storage_hotspot_random_forest.model
                - models/distribution_efficiency_random_forest.model

                Error:
                %s

                To fix this, run the baseline, model-training, and evaluation commands again from the project root.
                """.formatted(cause.getMessage()));

        JOptionPane.showMessageDialog(
                this,
                "The comparison could not be loaded.\n\n" + cause.getMessage(),
                "Model comparison error",
                JOptionPane.ERROR_MESSAGE);
    }

    private void setButtonsEnabled(boolean enabled) {
        loadButton.setEnabled(enabled && roleCanViewComparison);
        exportButton.setEnabled(enabled && roleCanExportComparison && !currentDecisions.isEmpty());
    }

    private String formatMetric(double value) {
        if (Double.isNaN(value)) {
            return "N/A";
        }

        return String.format("%.4f", value);
    }
}