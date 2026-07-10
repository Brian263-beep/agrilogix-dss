package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.features.ModelFeaturePlan;
import zw.ac.msu.gmbdss.security.RoleAccessPolicy;
import zw.ac.msu.gmbdss.security.UserRole;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

final class OperationalModelPanel extends JPanel {
    private final ModelFeaturePlan plan;
    private final Map<String, JTextField> fields = new LinkedHashMap<>();
    private final RecommendationCard recommendationCard = new RecommendationCard();
    private final JButton sampleButton = new JButton("Load Sample Data");
    private final JButton clearButton = new JButton("Clear Form");
    private final JButton predictButton = new JButton("Generate Recommendation");
    private final JButton exportButton = new JButton("Export Report");
    private PredictionOutcome lastPredictionOutcome;
    private Map<String, String> sampleData = Map.of();
    private PredictionHandler predictionHandler;
    private Consumer<ExecutiveInsight> insightConsumer = ignored -> { };
    private boolean roleCanGenerate = true;
    private boolean roleCanExport = true;
    private boolean panelReady = true;

    OperationalModelPanel(ModelFeaturePlan plan, String guidance) {
        super(new BorderLayout(16, 16));
        this.plan = plan;
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        add(createIntroduction(guidance), BorderLayout.NORTH);

        JScrollPane formScroll = new JScrollPane(createForm());
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);
        formScroll.setMinimumSize(new Dimension(540, 420));

        JPanel resultSide = new JPanel();
        resultSide.setLayout(new BoxLayout(resultSide, BoxLayout.Y_AXIS));
        resultSide.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        resultSide.add(recommendationCard);
        resultSide.add(Box.createVerticalGlue());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formScroll, resultSide);
        split.setResizeWeight(0.68);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);

        GuiTheme.secondaryButton(sampleButton);
        GuiTheme.secondaryButton(clearButton);
        GuiTheme.secondaryButton(exportButton);
        GuiTheme.primaryButton(predictButton);
        sampleButton.addActionListener(event -> loadSampleData());
        clearButton.addActionListener(event -> clearForm());
        predictButton.addActionListener(event -> predict());
        exportButton.addActionListener(event -> {
            if (lastPredictionOutcome != null) {
                ReportExportService.exportOperationalReport(
                        this,
                        plan.modelName(),
                        lastPredictionOutcome.view(),
                        lastPredictionOutcome.insight());
            } else {
                ReportExportService.exportOperationalReport(this, plan.modelName(), null, null);
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(sampleButton);
        actions.add(clearButton);
        actions.add(exportButton);
        actions.add(predictButton);
        add(actions, BorderLayout.SOUTH);
        setActionsEnabled(false);
    }

    void configure(Map<String, String> sample, PredictionHandler handler) {
        configure(sample, handler, ignored -> { });
    }

    void configure(
            Map<String, String> sample,
            PredictionHandler handler,
            Consumer<ExecutiveInsight> insightConsumer) {
        sampleData = Map.copyOf(sample);
        predictionHandler = handler;
        this.insightConsumer = insightConsumer;
        loadSampleData();
        setActionsEnabled(true);
    }

    void applyRoleAccess(UserRole role) {
        roleCanGenerate = RoleAccessPolicy.canGeneratePredictions(role);
        roleCanExport = RoleAccessPolicy.canExportReports(role);

        predictButton.setToolTipText(roleCanGenerate
                ? "Generate this operational model recommendation."
                : "Your role is read-only. Operational prediction is restricted.");

        exportButton.setToolTipText(roleCanExport
                ? "Export the latest operational report."
                : "Your role is read-only. Operational report export is restricted.");

        refreshActionPermissions();
    }

    private void refreshActionPermissions() {
        sampleButton.setEnabled(panelReady);
        clearButton.setEnabled(panelReady);

        predictButton.setEnabled(panelReady && roleCanGenerate);
        exportButton.setEnabled(panelReady && roleCanExport && lastPredictionOutcome != null);
    }

    void setActionsEnabled(boolean enabled) {
        panelReady = enabled;
        refreshActionPermissions();
    }

    private JComponent createIntroduction(String guidance) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        JLabel title = new JLabel(plan.modelName());
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(GuiTheme.DARK_GREEN);
        JLabel description = new JLabel("<html>" + guidance + "</html>");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        description.setForeground(GuiTheme.MUTED);
        panel.add(title, BorderLayout.NORTH);
        panel.add(description, BorderLayout.CENTER);
        return panel;
    }

    private JComponent createForm() {
        JPanel outer = new JPanel(new BorderLayout());
        GuiTheme.card(outer);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 6, 5, 10);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        for (String feature : plan.selectedFeatures()) {
            JLabel label = new JLabel(GuiInputParser.label(feature));
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            JTextField field = new JTextField(17);
            field.setToolTipText("Training column: " + feature);
            fields.put(feature, field);

            int side = row % 2;
            int gridRow = row / 2;
            constraints.gridy = gridRow;
            constraints.gridx = side * 2;
            constraints.weightx = 0.0;
            grid.add(label, constraints);
            constraints.gridx = side * 2 + 1;
            constraints.weightx = 1.0;
            grid.add(field, constraints);
            row++;
        }

        constraints.gridy = (row + 1) / 2;
        constraints.gridx = 0;
        constraints.gridwidth = 4;
        constraints.weighty = 1.0;
        grid.add(Box.createVerticalGlue(), constraints);
        outer.add(grid, BorderLayout.NORTH);
        return outer;
    }

    private void loadSampleData() {
        fields.forEach((feature, field) -> field.setText(sampleData.getOrDefault(feature, "")));
        lastPredictionOutcome = null;
        exportButton.setEnabled(false);
    }

    private void clearForm() {
        fields.values().forEach(field -> field.setText(""));
        lastPredictionOutcome = null;
        exportButton.setEnabled(false);
    }

    private void predict() {
        if (predictionHandler == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "The models are still loading. Please wait.",
                    "Models loading",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        if (!roleCanGenerate) {
            JOptionPane.showMessageDialog(
                    this,
                    "Your role does not permit generating operational predictions. Please contact an administrator.",
                    "Permission Denied",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Map<String, String> raw = new LinkedHashMap<>();
        fields.forEach((feature, field) -> raw.put(feature, field.getText()));
        final Map<String, Object> parsed;
        try {
            parsed = GuiInputParser.parse(plan, raw);
        } catch (IllegalArgumentException exception) {
            recommendationCard.showError(exception.getMessage());
            return;
        }

        setActionsEnabled(false);
        recommendationCard.showBusy();
        new SwingWorker<PredictionOutcome, Void>() {
            @Override
            protected PredictionOutcome doInBackground() throws Exception {
                return predictionHandler.predict(parsed);
            }

            @Override
            protected void done() {
                setActionsEnabled(true);
                try {
                    PredictionOutcome outcome = get();
                    lastPredictionOutcome = outcome;
                    exportButton.setEnabled(true);
                    recommendationCard.showResult(outcome.view());
                    insightConsumer.accept(outcome.insight());
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    recommendationCard.showError(cause.getMessage());
                }
            }
        }.execute();
    }

    @FunctionalInterface
    interface PredictionHandler {
        PredictionOutcome predict(Map<String, Object> inputs) throws Exception;
    }

    record PredictionOutcome(RecommendationView view, ExecutiveInsight insight) {
    }
}