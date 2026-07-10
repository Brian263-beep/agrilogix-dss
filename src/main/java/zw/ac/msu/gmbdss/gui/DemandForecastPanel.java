package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.security.RoleAccessPolicy;
import zw.ac.msu.gmbdss.security.UserRole;
import zw.ac.msu.gmbdss.service.DemandForecastRequest;
import zw.ac.msu.gmbdss.service.DemandForecastResult;
import zw.ac.msu.gmbdss.service.DemandHistoryPoint;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class DemandForecastPanel extends JPanel {
    private static final String[] COLUMNS = {
            "Month (YYYY-MM-DD)", "Demand Units", "Selling Price USD",
            "Rainfall mm", "Temperature C", "Opening Stock Units"
    };

    private final JTextField depotField = new JTextField(14);
    private final JTextField productField = new JTextField(14);
    private final JTextField latestMonthField = new JTextField(12);
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 12);
    private final JTable historyTable = new JTable(tableModel);
    private final RecommendationCard recommendationCard = new RecommendationCard();
    private final JButton sampleButton = new JButton("Load Sample Data");
    private final JButton historyButton = new JButton("Load Previous Records");
    private final JButton clearButton = new JButton("Clear Form");
    private final JButton predictButton = new JButton("Generate Forecast");
    private final JButton exportButton = new JButton("Export Forecast Report");
    private DemandForecastResult lastForecastResult;
    private DemandForecastRequest sampleRequest;
    private ForecastHandler forecastHandler;
    private HistoryHandler historyHandler;
    private Consumer<ExecutiveInsight> insightConsumer = ignored -> { };
    private boolean roleCanGenerate = true;
    private boolean roleCanExport = true;
    private boolean panelReady = true;

    DemandForecastPanel() {
        super(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        add(createIntroduction(), BorderLayout.NORTH);

        JPanel inputCard = createInputCard();
        JPanel resultSide = new JPanel();
        resultSide.setLayout(new BoxLayout(resultSide, BoxLayout.Y_AXIS));
        resultSide.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        resultSide.add(recommendationCard);
        resultSide.add(Box.createVerticalGlue());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputCard, resultSide);
        split.setResizeWeight(0.72);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);

        GuiTheme.secondaryButton(sampleButton);
        GuiTheme.secondaryButton(historyButton);
        GuiTheme.secondaryButton(clearButton);
        GuiTheme.secondaryButton(exportButton);
        GuiTheme.primaryButton(predictButton);
        sampleButton.addActionListener(event -> loadSample());
        historyButton.addActionListener(event -> loadPreviousRecords());
        clearButton.addActionListener(event -> clearForm());
        predictButton.addActionListener(event -> forecast());
        exportButton.addActionListener(event ->
                ReportExportService.exportDemandForecast(this, lastForecastResult));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.add(sampleButton);
        actions.add(historyButton);
        actions.add(clearButton);
        actions.add(exportButton);
        actions.add(predictButton);
        add(actions, BorderLayout.SOUTH);
        setActionsEnabled(false);
    }

    void configure(
            DemandForecastRequest sample,
            HistoryHandler historyLoader,
            ForecastHandler handler) {
        configure(sample, historyLoader, handler, ignored -> { });
    }

    void configure(
            DemandForecastRequest sample,
            HistoryHandler historyLoader,
            ForecastHandler handler,
            Consumer<ExecutiveInsight> insightConsumer) {
        sampleRequest = sample;
        historyHandler = historyLoader;
        forecastHandler = handler;
        this.insightConsumer = insightConsumer;
        loadSample();
        setActionsEnabled(true);
    }

    void applyRoleAccess(UserRole role) {
        roleCanGenerate = RoleAccessPolicy.canGeneratePredictions(role);
        roleCanExport = RoleAccessPolicy.canExportReports(role);

        predictButton.setToolTipText(roleCanGenerate
                ? "Generate a demand forecast."
                : "Your role is read-only. Demand forecasting is restricted.");

        exportButton.setToolTipText(roleCanExport
                ? "Export the latest demand forecast report."
                : "Your role is read-only. Report export is restricted.");

        refreshActionPermissions();
    }

    private void refreshActionPermissions() {
        sampleButton.setEnabled(panelReady);
        historyButton.setEnabled(panelReady);
        clearButton.setEnabled(panelReady);

        predictButton.setEnabled(panelReady && roleCanGenerate);
        exportButton.setEnabled(panelReady && roleCanExport && lastForecastResult != null);

        historyTable.setEnabled(panelReady);
    }

    void setActionsEnabled(boolean enabled) {
        panelReady = enabled;
        refreshActionPermissions();
    }

    private JPanel createIntroduction() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        JLabel title = new JLabel("Input Demand Forecasting");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(GuiTheme.DARK_GREEN);
        JLabel description = new JLabel(
                "<html>Enter one depot, one product, and exactly 12 consecutive months of history. "
                        + "The LSTM predicts demand for the following month.</html>");
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        description.setForeground(GuiTheme.MUTED);
        panel.add(title, BorderLayout.NORTH);
        panel.add(description, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createInputCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        GuiTheme.card(card);

        JPanel identifiers = new JPanel(new GridBagLayout());
        identifiers.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(0, 0, 0, 10);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridx = 0;
        identifiers.add(new JLabel("Depot ID"), constraints);
        constraints.gridx = 1;
        identifiers.add(depotField, constraints);
        constraints.gridx = 2;
        identifiers.add(new JLabel("Product ID"), constraints);
        constraints.gridx = 3;
        constraints.weightx = 1.0;
        identifiers.add(productField, constraints);
        constraints.gridy = 1;
        constraints.gridx = 0;
        constraints.insets = new Insets(10, 0, 0, 10);
        identifiers.add(new JLabel("Latest Completed Month"), constraints);
        constraints.gridx = 1;
        constraints.gridwidth = 2;
        identifiers.add(latestMonthField, constraints);
        constraints.gridx = 3;
        constraints.gridwidth = 1;
        JLabel format = new JLabel("YYYY-MM-DD");
        format.setForeground(GuiTheme.MUTED);
        identifiers.add(format, constraints);
        card.add(identifiers, BorderLayout.NORTH);

        historyTable.setRowHeight(25);
        historyTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {145, 105, 125, 95, 105, 125};
        for (int index = 0; index < widths.length; index++) {
            historyTable.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        }
        JScrollPane tableScroll = new JScrollPane(historyTable);
        tableScroll.setPreferredSize(new Dimension(760, 355));
        card.add(tableScroll, BorderLayout.CENTER);

        JLabel note = new JLabel(
                "Dates must be consecutive month starts, for example 2024-01-01 through 2024-12-01.");
        note.setForeground(GuiTheme.MUTED);
        note.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        card.add(note, BorderLayout.SOUTH);
        return card;
    }

    private void loadSample() {
        if (sampleRequest == null) {
            return;
        }
        depotField.setText(sampleRequest.depotId());
        productField.setText(sampleRequest.productId());
        latestMonthField.setText(sampleRequest.history()
                .get(sampleRequest.history().size() - 1).date().toString());
        populateHistory(sampleRequest);
    }

    private void populateHistory(DemandForecastRequest request) {
        for (int row = 0; row < 12; row++) {
            DemandHistoryPoint point = request.history().get(row);
            tableModel.setValueAt(point.date(), row, 0);
            tableModel.setValueAt(point.demandUnits(), row, 1);
            tableModel.setValueAt(point.sellingPriceUsd(), row, 2);
            tableModel.setValueAt(point.rainfallMm(), row, 3);
            tableModel.setValueAt(point.averageTemperatureC(), row, 4);
            tableModel.setValueAt(point.openingStockUnits(), row, 5);
        }
    }

    private void clearForm() {
        depotField.setText("");
        productField.setText("");
        latestMonthField.setText("");
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            for (int column = 0; column < tableModel.getColumnCount(); column++) {
                tableModel.setValueAt("", row, column);
            }
        }
        lastForecastResult = null;
        exportButton.setEnabled(false);
    }

    private void loadPreviousRecords() {
        if (historyHandler == null) {
            return;
        }
        String depot = depotField.getText().trim();
        String product = productField.getText().trim();
        final LocalDate latestMonth;
        try {
            if (depot.isEmpty() || product.isEmpty()) {
                throw new IllegalArgumentException("Depot ID and Product ID are required.");
            }
            latestMonth = LocalDate.parse(latestMonthField.getText().trim());
        } catch (DateTimeParseException exception) {
            recommendationCard.showError("Latest Completed Month must use YYYY-MM-DD.");
            return;
        } catch (IllegalArgumentException exception) {
            recommendationCard.showError(exception.getMessage());
            return;
        }

        setActionsEnabled(false);
        recommendationCard.showBusy();
        new SwingWorker<DemandForecastRequest, Void>() {
            @Override
            protected DemandForecastRequest doInBackground() throws Exception {
                return historyHandler.load(depot, product, latestMonth);
            }

            @Override
            protected void done() {
                setActionsEnabled(true);
                try {
                    DemandForecastRequest request = get();
                    populateHistory(request);
                    recommendationCard.showResult(new RecommendationView(
                            "Monthly records loaded",
                            "12 months ready",
                            "READY TO FORECAST",
                            "Records through " + latestMonth
                                    + " were loaded. The forecast will be for "
                                    + latestMonth.plusMonths(1) + ".",
                            GuiTheme.GOOD));
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    recommendationCard.showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private void forecast() {
        if (forecastHandler == null) {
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
                    "Your role does not permit generating new demand forecasts. Please contact an administrator.",
                    "Permission Denied",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        final DemandForecastRequest request;
        try {
            request = readRequest();
        } catch (IllegalArgumentException exception) {
            recommendationCard.showError(exception.getMessage());
            return;
        }

        setActionsEnabled(false);
        recommendationCard.showBusy();
        new SwingWorker<DemandForecastResult, Void>() {
            @Override
            protected DemandForecastResult doInBackground() throws Exception {
                return forecastHandler.forecast(request);
            }

            @Override
            protected void done() {
                setActionsEnabled(true);
                try {
                    DemandForecastResult result = get();
                    lastForecastResult = result;
                    exportButton.setEnabled(true);
                    recommendationCard.showResult(new RecommendationView(
                            "Forecast for " + result.forecastMonth(),
                            String.format("%,.0f units", result.forecastUnits()),
                            "PLANNING ESTIMATE",
                            result.recommendation(),
                            GuiTheme.GOOD));
                    insightConsumer.accept(new ExecutiveInsight(
                            "Demand Forecast",
                            "Demand forecast for " + result.forecastMonth(),
                            String.format("%,.0f units", result.forecastUnits()),
                            "PLANNING ESTIMATE",
                            String.format(
                                    "The demand module expects %,.0f units for %s at depot %s and product %s.",
                                    result.forecastUnits(),
                                    result.forecastMonth(),
                                    result.depotId(),
                                    result.productId()),
                            "Priority: compare the forecast with current stock, procurement lead time, and depot allocation policy.",
                            "Demand is produced by the LSTM using 12 consecutive monthly observations.",
                            GuiTheme.GOOD));
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    recommendationCard.showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private DemandForecastRequest readRequest() {
        String depot = depotField.getText().trim();
        String product = productField.getText().trim();
        if (depot.isEmpty() || product.isEmpty()) {
            throw new IllegalArgumentException("Depot ID and Product ID are required.");
        }

        List<DemandHistoryPoint> history = new ArrayList<>();
        for (int row = 0; row < 12; row++) {
            try {
                LocalDate date = LocalDate.parse(cell(row, 0));
                history.add(new DemandHistoryPoint(
                        date,
                        number(row, 1),
                        number(row, 2),
                        number(row, 3),
                        number(row, 4),
                        number(row, 5)));
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException(
                        "Row " + (row + 1) + " needs a date written as YYYY-MM-DD.", exception);
            }
        }
        return new DemandForecastRequest(depot, product, history);
    }

    private String cell(int row, int column) {
        Object value = tableModel.getValueAt(row, column);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(
                    "Row " + (row + 1) + ", " + COLUMNS[column] + " is required.");
        }
        return value.toString().trim();
    }

    private double number(int row, int column) {
        String value = cell(row, column);
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) {
                throw new NumberFormatException("not finite");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Row " + (row + 1) + ", " + COLUMNS[column] + " must be a valid number.",
                    exception);
        }
    }

    @FunctionalInterface
    interface ForecastHandler {
        DemandForecastResult forecast(DemandForecastRequest request) throws Exception;
    }

    @FunctionalInterface
    interface HistoryHandler {
        DemandForecastRequest load(
                String depotId,
                String productId,
                LocalDate latestCompletedMonth) throws Exception;
    }
}