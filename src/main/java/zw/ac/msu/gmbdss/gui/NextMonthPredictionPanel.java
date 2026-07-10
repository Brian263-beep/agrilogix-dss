package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.security.RoleAccessPolicy;
import zw.ac.msu.gmbdss.security.UserRole;
import zw.ac.msu.gmbdss.service.DailyOperationalRecord;
import zw.ac.msu.gmbdss.service.NextMonthPredictionRequest;
import zw.ac.msu.gmbdss.service.NextMonthPredictionResult;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class NextMonthPredictionPanel extends JPanel {
    private static final String[] COLUMNS = {
            "Date", "Demand", "Price USD", "Rainfall mm", "Temp C",
            "Available Stock", "Delivery Days", "Truck Tonnes", "Trips", "Fuel USD/L"
    };
    private final JTextField depotField = new JTextField(12);
    private final JTextField productField = new JTextField(12);
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 25);
    private final JTable table = new JTable(model);
    private final JEditorPane resultPane = new JEditorPane("text/html", readyHtml());
    private final JButton sampleButton = new JButton("Load 25-Day Sample");
    private final JButton clearButton = new JButton("Clear");
    private final JButton predictButton = new JButton("Predict Next Month");
    private final JButton exportButton = new JButton("Export Executive Summary");
    private NextMonthPredictionResult lastPredictionResult;
    private NextMonthPredictionRequest sample;
    private PredictionHandler handler;
    private Consumer<NextMonthPredictionResult> resultConsumer = ignored -> { };
    private boolean roleCanGenerate = true;
    private boolean roleCanExport = true;
    private boolean panelReady = true;

    NextMonthPredictionPanel() {
        super(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(introduction(), BorderLayout.NORTH);

        JPanel inputs = new JPanel(new BorderLayout(0, 12));
        GuiTheme.card(inputs);
        JPanel identity = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        identity.setOpaque(false);
        identity.add(new JLabel("Depot ID"));
        identity.add(depotField);
        identity.add(new JLabel("Product ID"));
        identity.add(productField);
        inputs.add(identity, BorderLayout.NORTH);

        table.setRowHeight(24);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {100, 78, 80, 85, 68, 105, 95, 90, 65, 85};
        for (int index = 0; index < widths.length; index++) {
            table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        }
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(820, 470));
        inputs.add(tableScroll, BorderLayout.CENTER);
        JLabel rule = new JLabel(
                "Exactly 25 unique dates from one completed month are required. Dates use YYYY-MM-DD.");
        rule.setForeground(GuiTheme.MUTED);
        inputs.add(rule, BorderLayout.SOUTH);

        resultPane.setEditable(false);
        resultPane.setBorder(GuiTheme.cardBorder());
        resultPane.setBackground(GuiTheme.CARD);
        JScrollPane results = new JScrollPane(resultPane);
        results.setBorder(null);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputs, results);
        split.setResizeWeight(0.68);
        split.setDividerSize(8);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        GuiTheme.secondaryButton(sampleButton);
        GuiTheme.secondaryButton(clearButton);
        GuiTheme.secondaryButton(exportButton);
        GuiTheme.primaryButton(predictButton);
        sampleButton.addActionListener(event -> loadSample());
        clearButton.addActionListener(event -> clear());
        predictButton.addActionListener(event -> predict());
        exportButton.addActionListener(event ->
                ReportExportService.exportExecutiveSummary(this, lastPredictionResult));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(sampleButton);
        actions.add(clearButton);
        actions.add(exportButton);
        actions.add(predictButton);
        add(actions, BorderLayout.SOUTH);
        setActionsEnabled(false);
    }

    void configure(NextMonthPredictionRequest sample, PredictionHandler handler) {
        configure(sample, handler, ignored -> { });
    }

    void configure(
            NextMonthPredictionRequest sample,
            PredictionHandler handler,
            Consumer<NextMonthPredictionResult> resultConsumer) {
        this.sample = sample;
        this.handler = handler;
        this.resultConsumer = resultConsumer;
        loadSample();
        setActionsEnabled(true);
    }

    void applyRoleAccess(UserRole role) {
        roleCanGenerate = RoleAccessPolicy.canGeneratePredictions(role);
        roleCanExport = RoleAccessPolicy.canExportReports(role);

        predictButton.setToolTipText(roleCanGenerate
                ? "Predict next month's demand, storage, and efficiency outlook."
                : "Your role is read-only. Next-month prediction is restricted.");

        exportButton.setToolTipText(roleCanExport
                ? "Export the latest executive summary report."
                : "Your role is read-only. Executive report export is restricted.");

        refreshActionPermissions();
    }

    private void refreshActionPermissions() {
        sampleButton.setEnabled(panelReady);
        clearButton.setEnabled(panelReady);

        predictButton.setEnabled(panelReady && roleCanGenerate);
        exportButton.setEnabled(panelReady && roleCanExport && lastPredictionResult != null);

        table.setEnabled(panelReady);
    }

    private void setActionsEnabled(boolean enabled) {
        panelReady = enabled;
        refreshActionPermissions();
    }

    private JPanel introduction() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        JLabel title = new JLabel("25-Day Next-Month Decision Support");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(GuiTheme.DARK_GREEN);
        JLabel description = new JLabel(
                "<html>Capture 25 daily records from the completed month. The DSS aggregates them, "
                        + "adds earlier stored history, and produces next-month demand, storage, and distribution guidance.</html>");
        description.setForeground(GuiTheme.MUTED);
        panel.add(title, BorderLayout.NORTH);
        panel.add(description, BorderLayout.CENTER);
        return panel;
    }

    private void loadSample() {
        if (sample == null) {
            return;
        }
        depotField.setText(sample.depotId());
        productField.setText(sample.productId());
        for (int row = 0; row < 25; row++) {
            DailyOperationalRecord value = sample.dailyRecords().get(row);
            Object[] cells = {
                    value.date(), value.demandUnits(), value.sellingPriceUsd(), value.rainfallMm(),
                    value.averageTemperatureC(), value.availableStockUnits(),
                    value.plannedDeliveryDays(), value.truckCapacityTonnes(),
                    value.tripsPlanned(), value.fuelPriceUsdLitre()
            };
            for (int column = 0; column < cells.length; column++) {
                model.setValueAt(cells[column], row, column);
            }
        }
        resultPane.setText(readyHtml());
        lastPredictionResult = null;
        exportButton.setEnabled(false);
    }

    private void clear() {
        depotField.setText("");
        productField.setText("");
        for (int row = 0; row < model.getRowCount(); row++) {
            for (int column = 0; column < model.getColumnCount(); column++) {
                model.setValueAt("", row, column);
            }
        }
        resultPane.setText(readyHtml());
        lastPredictionResult = null;
        exportButton.setEnabled(false);
    }

    private void predict() {
        if (!roleCanGenerate) {
            resultPane.setText(errorHtml("Your role does not permit generating next-month predictions. Please contact an administrator."));
            return;
        }

        final NextMonthPredictionRequest request;
        try {
            request = readRequest();
        } catch (IllegalArgumentException exception) {
            resultPane.setText(errorHtml(exception.getMessage()));
            return;
        }
        setActionsEnabled(false);
        resultPane.setText("<html><body style='font-family:Segoe UI;padding:18px'><h2>Calculating...</h2>"
                + "<p>The 25 daily records are being validated and aggregated.</p></body></html>");
        new SwingWorker<NextMonthPredictionResult, Void>() {
            @Override
            protected NextMonthPredictionResult doInBackground() throws Exception {
                return handler.predict(request);
            }

            @Override
            protected void done() {
                setActionsEnabled(true);
                try {
                    NextMonthPredictionResult result = get();
                    lastPredictionResult = result;
                    exportButton.setEnabled(true);
                    resultPane.setText(resultHtml(result));
                    resultConsumer.accept(result);
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    resultPane.setText(errorHtml(cause.getMessage()));
                }
            }
        }.execute();
    }

    private NextMonthPredictionRequest readRequest() {
        String depot = depotField.getText().trim();
        String product = productField.getText().trim();
        if (depot.isEmpty() || product.isEmpty()) {
            throw new IllegalArgumentException("Depot ID and Product ID are required.");
        }
        List<DailyOperationalRecord> records = new ArrayList<>();
        for (int row = 0; row < 25; row++) {
            try {
                records.add(new DailyOperationalRecord(
                        LocalDate.parse(cell(row, 0)),
                        number(row, 1), number(row, 2), number(row, 3), number(row, 4),
                        number(row, 5), number(row, 6), number(row, 7), number(row, 8),
                        number(row, 9)));
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException(
                        "Daily row " + (row + 1) + " needs a date written as YYYY-MM-DD.", exception);
            }
        }
        return new NextMonthPredictionRequest(depot, product, records);
    }

    private String cell(int row, int column) {
        Object value = model.getValueAt(row, column);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(
                    "Daily row " + (row + 1) + ", " + COLUMNS[column] + " is required.");
        }
        return value.toString().trim();
    }

    private double number(int row, int column) {
        try {
            double value = Double.parseDouble(cell(row, column));
            if (!Double.isFinite(value)) {
                throw new NumberFormatException("not finite");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Daily row " + (row + 1) + ", " + COLUMNS[column] + " must be a number.", exception);
        }
    }

    private static String readyHtml() {
        return "<html><body style='font-family:Segoe UI;padding:18px;color:#1f2926'>"
                + "<h2 style='color:#0e3e2b'>Next-month recommendations</h2>"
                + "<p>Load the learning sample or enter 25 validated daily records, then select "
                + "<b>Predict Next Month</b>.</p></body></html>";
    }

    private String errorHtml(String message) {
        return "<html><body style='font-family:Segoe UI;padding:18px'>"
                + "<h2 style='color:#b12f2f'>Entry validation failed</h2><p>"
                + escape(message) + "</p></body></html>";
    }

    private String resultHtml(NextMonthPredictionResult result) {
        return "<html><body style='font-family:Segoe UI;padding:18px;color:#1f2926'>"
                + "<h2 style='color:#0e3e2b'>Prediction month: " + result.predictionMonth() + "</h2>"
                + "<p>Validated and aggregated <b>25 daily records</b> from "
                + result.observationMonth() + ".</p><hr>"
                + "<h3>Input demand</h3><p style='font-size:20px'><b>"
                + String.format("%,.0f units", result.demandForecast().forecastUnits()) + "</b></p><p>"
                + escape(result.demandForecast().recommendation()) + "</p>"
                + "<h3>Storage scenario</h3><p style='font-size:20px'><b>"
                + String.format("%.2f%% - %s", result.hotspotPrediction().hotspotProbability() * 100.0,
                result.hotspotPrediction().riskLevel()) + "</b></p><p>"
                + escape(result.hotspotPrediction().recommendation()) + "</p>"
                + "<h3>Distribution scenario</h3><p style='font-size:20px'><b>"
                + String.format("%.2f%% - %s", result.efficiencyPrediction().predictedEfficiencyPercent(),
                result.efficiencyPrediction().performanceBand().replace('_', ' ')) + "</b></p><p>"
                + escape(result.efficiencyPrediction().recommendation()) + "</p><hr>"
                + "<p style='color:#9b6818'><b>Method note:</b> "
                + escape(result.methodologicalWarning()) + "</p></body></html>";
    }

    private String escape(String value) {
        if (value == null) {
            return "Unexpected error.";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @FunctionalInterface
    interface PredictionHandler {
        NextMonthPredictionResult predict(NextMonthPredictionRequest request) throws Exception;
    }
}