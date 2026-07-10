package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.service.EfficiencyPredictionResult;
import zw.ac.msu.gmbdss.service.GmbDecisionSupportService;
import zw.ac.msu.gmbdss.service.HotspotPredictionResult;
import zw.ac.msu.gmbdss.service.MonthlyDemandHistoryService;
import zw.ac.msu.gmbdss.service.DailyOperationsSampleService;
import zw.ac.msu.gmbdss.service.NextMonthPredictionService;
import zw.ac.msu.gmbdss.service.Stage9DemoData;
import zw.ac.msu.gmbdss.service.Stage9DemoDataLoader;
import zw.ac.msu.gmbdss.security.AuditTrailService;
import zw.ac.msu.gmbdss.security.AuthenticationService;
import zw.ac.msu.gmbdss.security.UserRole;
import zw.ac.msu.gmbdss.security.RoleAccessPolicy;
import zw.ac.msu.gmbdss.security.UserSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public final class GmbDecisionSupportFrame extends JFrame {
    static {
        GuiTheme.install();
    }

    private final DemandForecastPanel demandPanel = new DemandForecastPanel();
    private final NextMonthPredictionPanel nextMonthPanel = new NextMonthPredictionPanel();
    private final ExecutiveDashboardPanel executiveDashboard = new ExecutiveDashboardPanel();
    private final ModelComparisonPanel modelComparisonPanel = new ModelComparisonPanel();
    private final OperationalModelPanel hotspotPanel = new OperationalModelPanel(
            FeatureCatalog.storageHotspot(),
            "Enter the depot, location, capacity, and weather information. "
                    + "Because this model is still a supervised pilot, HIGH and WATCH results require staff review.");
    private final OperationalModelPanel efficiencyPanel = new OperationalModelPanel(
            FeatureCatalog.distributionEfficiency(),
            "Enter the proposed product and delivery-plan information. "
                    + "The model estimates expected distribution efficiency before operations finish.");
    private final JLabel statusLabel = new JLabel("Loading trained models...");
    private final JProgressBar progressBar = new JProgressBar();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel roleAccessLabel = new JLabel();
    private final UserSession session;
    private final AuthenticationService authentication;
    private final AuditTrailService audit;

    public GmbDecisionSupportFrame(
            UserSession session,
            AuthenticationService authentication,
            AuditTrailService audit) {
        super("AgriLogix Decision Support System");
        this.session = session;
        this.authentication = authentication;
        this.audit = audit;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 720));
        setSize(1320, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);
        tabs.addTab("25-Day Next Month", nextMonthPanel);
        tabs.addTab("Executive Overview (All Modules)", executiveDashboard);
        tabs.addTab("Model Comparison", modelComparisonPanel);
        tabs.addTab("Demand Forecast", demandPanel);
        tabs.addTab("Storage Hotspot", hotspotPanel);
        tabs.addTab("Distribution Efficiency", efficiencyPanel);

        if (RoleAccessPolicy.canViewAuditTrail(session.role())) {
            tabs.addTab("Audit Trail", new AuditTrailPanel(audit));
        }

        applyRoleAccess();

        add(tabs, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                audit.record(session, "LOGOUT", "SUCCESS", "Desktop application closed");
            }
        });

        loadModels();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(GuiTheme.DARK_GREEN);
        header.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JLabel title = new JLabel("AgriLogix Decision Support System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel subtitle = new JLabel(
                "Machine-learning recommendations for input demand, storage risk, and distribution planning");
        subtitle.setForeground(new Color(220, 234, 226));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel titles = new JPanel(new BorderLayout(0, 3));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.WEST);

        JPanel identity = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        identity.setOpaque(false);
        JLabel user = new JLabel(session.username() + " | " + session.role().name().replace('_', ' '));
        user.setForeground(Color.WHITE);
        JLabel badge = new JLabel("AgriLogix DSS");
        badge.setForeground(GuiTheme.GOLD);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 18));
        identity.add(user);
        identity.add(badge);
        JButton signOut = new JButton("Sign Out");
        GuiTheme.secondaryButton(signOut);
        signOut.addActionListener(event -> {
            audit.record(session, "LOGOUT", "SUCCESS", "User selected Sign Out");
            dispose();
        });
        identity.add(signOut);
        header.add(identity, BorderLayout.EAST);
        return header;
    }

    private JPanel createStatusBar() {
        JPanel status = new JPanel(new BorderLayout(10, 0));
        status.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 219, 214)),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(GuiTheme.MUTED);
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(120, 8));

        JPanel leftStatus = new JPanel(new GridLayout(2, 1, 0, 2));
        leftStatus.setOpaque(false);

        roleAccessLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        roleAccessLabel.setForeground(GuiTheme.MUTED);

        leftStatus.add(statusLabel);
        leftStatus.add(roleAccessLabel);

        status.add(leftStatus, BorderLayout.WEST);
        status.add(progressBar, BorderLayout.EAST);
        return status;
    }

    private void loadModels() {
        new SwingWorker<LoadedApplication, Void>() {
            @Override
            protected LoadedApplication doInBackground() throws Exception {
                Stage9DemoData demo = new Stage9DemoDataLoader().load();
                GmbDecisionSupportService service = new GmbDecisionSupportService();
                return new LoadedApplication(service, demo);
            }

            @Override
            protected void done() {
                try {
                    LoadedApplication loaded = get();
                    configurePanels(loaded.service(), loaded.demo());
                    progressBar.setIndeterminate(false);
                    progressBar.setValue(100);
                    progressBar.setVisible(false);
                    statusLabel.setText("Ready. All three trained models loaded successfully.");
                    statusLabel.setForeground(GuiTheme.GOOD);
                } catch (Exception exception) {
                    progressBar.setIndeterminate(false);
                    progressBar.setVisible(false);
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    statusLabel.setText("Models could not be loaded: " + cause.getMessage());
                    statusLabel.setForeground(GuiTheme.HIGH);
                    JOptionPane.showMessageDialog(
                            GmbDecisionSupportFrame.this,
                            "The trained models could not be loaded.\n\n" + cause.getMessage()
                                    + "\n\nOpen the project root in IntelliJ and confirm that the models folder exists.",
                            "Model loading error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void configurePanels(GmbDecisionSupportService service, Stage9DemoData demo) {
        MonthlyDemandHistoryService historyService = new MonthlyDemandHistoryService();
        NextMonthPredictionService nextMonthService = new NextMonthPredictionService(service);
        try {
            nextMonthPanel.configure(
                    new DailyOperationsSampleService().loadSample(),
                    request -> {
                        try {
                            var result = nextMonthService.predict(request);
                            audit.record(session, "NEXT_MONTH_PREDICTION", "SUCCESS",
                                    request.depotId() + " / " + request.productId()
                                            + " -> " + result.predictionMonth());
                            return result;
                        } catch (Exception exception) {
                            audit.record(session, "NEXT_MONTH_PREDICTION", "FAILURE", exception.getMessage());
                            throw exception;
                        }
                    },
                    this::showCombinedExecutiveInsight);
        } catch (Exception exception) {
            audit.record(session, "SAMPLE_LOAD", "FAILURE", exception.getMessage());
        }
        demandPanel.configure(
                demo.demandRequest(),
                historyService::loadPreviousMonths,
                request -> {
                    try {
                        var result = service.forecastDemand(request);
                        audit.record(session, "DEMAND_FORECAST", "SUCCESS",
                                request.depotId() + " / " + request.productId()
                                        + " -> " + result.forecastMonth());
                        return result;
                    } catch (RuntimeException exception) {
                        audit.record(session, "DEMAND_FORECAST", "FAILURE", exception.getMessage());
                        throw exception;
                    }
                },
                this::showExecutiveInsight);
        hotspotPanel.configure(demo.hotspotInputs(), inputs -> {
            try {
                HotspotPredictionResult result = service.identifyStorageHotspot(inputs);
                audit.record(session, "HOTSPOT_PREDICTION", "SUCCESS",
                        result.depotId() + " -> " + result.riskLevel());
                return hotspotView(result);
            } catch (Exception exception) {
                audit.record(session, "HOTSPOT_PREDICTION", "FAILURE", exception.getMessage());
                throw exception;
            }
        }, this::showExecutiveInsight);
        efficiencyPanel.configure(demo.efficiencyInputs(), inputs -> {
            try {
                EfficiencyPredictionResult result = service.predictDistributionEfficiency(inputs);
                audit.record(session, "EFFICIENCY_PREDICTION", "SUCCESS",
                        result.depotId() + " / " + result.productId()
                                + " -> " + result.performanceBand());
                return efficiencyView(result);
            } catch (Exception exception) {
                audit.record(session, "EFFICIENCY_PREDICTION", "FAILURE", exception.getMessage());
                throw exception;
            }
        }, this::showExecutiveInsight);
    }

    private void showCombinedExecutiveInsight(zw.ac.msu.gmbdss.service.NextMonthPredictionResult result) {
        executiveDashboard.update(result);
        tabs.setSelectedComponent(executiveDashboard);
        statusLabel.setText("Executive Overview updated from 25-Day Next Month prediction.");
    }

    private void showExecutiveInsight(ExecutiveInsight insight) {
        executiveDashboard.updateInsight(insight);
        tabs.setSelectedComponent(executiveDashboard);
        statusLabel.setText("Executive Overview updated from " + insight.module() + ".");
    }

    private void applyRoleAccess() {
        UserRole role = session.role();

        demandPanel.applyRoleAccess(role);
        nextMonthPanel.applyRoleAccess(role);
        hotspotPanel.applyRoleAccess(role);
        efficiencyPanel.applyRoleAccess(role);
        modelComparisonPanel.applyRoleAccess(role);

        roleAccessLabel.setText(RoleAccessPolicy.permissionSummary(role));

        audit.record(
                session,
                "ROLE_ACCESS_APPLIED",
                "SUCCESS",
                RoleAccessPolicy.readableRole(role) + " permissions applied");
    }

    private OperationalModelPanel.PredictionOutcome hotspotView(HotspotPredictionResult result) {
        Color color = switch (result.riskLevel()) {
            case "HIGH" -> GuiTheme.HIGH;
            case "WATCH" -> GuiTheme.WATCH;
            default -> GuiTheme.GOOD;
        };
        String review = result.humanReviewRequired()
                ? " Staff review is required."
                : " No immediate review was triggered, but continue normal monitoring.";
        RecommendationView view = new RecommendationView(
                "Storage risk for " + result.depotId(),
                String.format("%.2f%% hotspot probability", result.hotspotProbability() * 100.0),
                result.riskLevel(),
                result.recommendation() + review,
                color);
        ExecutiveInsight insight = new ExecutiveInsight(
                "Storage Hotspot",
                "Storage risk for " + result.depotId(),
                String.format("%.2f%% probability", result.hotspotProbability() * 100.0),
                result.riskLevel(),
                String.format(
                        "The storage module rates depot %s as %s risk with %.2f%% hotspot probability.",
                        result.depotId(),
                        result.riskLevel(),
                        result.hotspotProbability() * 100.0),
                result.humanReviewRequired()
                        ? "Priority: assign staff to verify current capacity, inbound grain, and transfer options."
                        : "Priority: continue routine storage monitoring and update records if depot conditions change.",
                "Storage hotspot results are risk alerts. HIGH and WATCH cases require human review before action.",
                color);
        return new OperationalModelPanel.PredictionOutcome(view, insight);
    }

    private OperationalModelPanel.PredictionOutcome efficiencyView(EfficiencyPredictionResult result) {
        Color color = switch (result.performanceBand()) {
            case "STRONG" -> GuiTheme.GOOD;
            case "ACCEPTABLE" -> GuiTheme.WATCH;
            default -> GuiTheme.HIGH;
        };
        RecommendationView view = new RecommendationView(
                "Expected distribution performance",
                String.format("%.2f%% efficiency", result.predictedEfficiencyPercent()),
                readableStatus(result.performanceBand()),
                result.recommendation(),
                color);
        ExecutiveInsight insight = new ExecutiveInsight(
                "Distribution Efficiency",
                "Distribution outlook for " + result.depotId() + " / " + result.productId(),
                String.format("%.2f%% efficiency", result.predictedEfficiencyPercent()),
                readableStatus(result.performanceBand()),
                String.format(
                        "The distribution module expects %.2f%% efficiency for depot %s and product %s, placing the plan in the %s band.",
                        result.predictedEfficiencyPercent(),
                        result.depotId(),
                        result.productId(),
                        readableStatus(result.performanceBand())),
                "NEEDS_ATTENTION".equals(result.performanceBand())
                        ? "Priority: revise delivery timing, trips, and stock availability before approval."
                        : "Priority: review delivery days and trips, then monitor actual performance against this estimate.",
                "Efficiency predictions support logistics planning and should be compared with actual delivery outcomes later.",
                color);
        return new OperationalModelPanel.PredictionOutcome(view, insight);
    }

    private String readableStatus(String value) {
        return value.replace('_', ' ');
    }

    private record LoadedApplication(
            GmbDecisionSupportService service,
            Stage9DemoData demo) {
    }
}