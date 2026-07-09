package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.service.NextMonthPredictionResult;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

final class ExecutiveDashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final MetricCard totalDemand = new MetricCard("Total predicted demand");
    private final MetricCard storageRisk = new MetricCard("Storage risk level");
    private final MetricCard efficiencyScore = new MetricCard("Distribution efficiency score");
    private final MetricCard reviewRequired = new MetricCard("Human review required");
    private final MetricCard planningStatus = new MetricCard("Overall planning status");

    private final InsightCard combined = new InsightCard("25-day combined outlook");
    private final InsightCard demand = new InsightCard("Demand forecasting insight");
    private final InsightCard storage = new InsightCard("Storage hotspot insight");
    private final InsightCard efficiency = new InsightCard("Distribution efficiency insight");

    private final StorySection narrative = new StorySection(
            "Executive narrative",
            "Generate predictions in any module to build the executive view.",
            GuiTheme.DARK_GREEN);

    private final StorySection action = new StorySection(
            "Priority action",
            "Priority actions will update as new module insights are generated.",
            GuiTheme.WATCH);

    private final StorySection note = new StorySection(
            "Governance and interpretation note",
            "Predictions support management decisions; they do not replace operational judgement.",
            GuiTheme.MUTED);

    ExecutiveDashboardPanel() {
        super(new BorderLayout(18, 18));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel heading = new JPanel(new BorderLayout());

        JLabel title = new JLabel("Executive Decision Overview");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(GuiTheme.DARK_GREEN);

        JLabel subtitle = new JLabel(
                "Version 2 dashboard with demand, storage, efficiency, review status, and planning readiness.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(GuiTheme.MUTED);

        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(0, 18));

        JPanel kpiCards = new JPanel(new GridLayout(1, 5, 14, 14));
        kpiCards.add(totalDemand);
        kpiCards.add(storageRisk);
        kpiCards.add(efficiencyScore);
        kpiCards.add(reviewRequired);
        kpiCards.add(planningStatus);

        centre.add(kpiCards, BorderLayout.NORTH);

        JPanel lowerSection = new JPanel(new BorderLayout(0, 18));

        JPanel insightCards = new JPanel(new GridLayout(2, 2, 14, 14));
        insightCards.add(combined);
        insightCards.add(demand);
        insightCards.add(storage);
        insightCards.add(efficiency);

        lowerSection.add(insightCards, BorderLayout.NORTH);

        JPanel stories = new JPanel(new GridLayout(3, 1, 0, 8));
        stories.add(narrative);
        stories.add(action);
        stories.add(note);

        lowerSection.add(stories, BorderLayout.CENTER);
        centre.add(lowerSection, BorderLayout.CENTER);

        add(centre, BorderLayout.CENTER);
    }

    void update(NextMonthPredictionResult result) {
        double forecastUnits = result.demandForecast().forecastUnits();
        String riskLevel = result.hotspotPrediction().riskLevel();
        double hotspotProbabilityPercent = result.hotspotPrediction().hotspotProbability() * 100.0;
        double efficiencyPercent = result.efficiencyPrediction().predictedEfficiencyPercent();
        String performanceBand = result.efficiencyPrediction().performanceBand();
        String displayBand = formatBand(performanceBand);
        boolean humanReview = result.hotspotPrediction().humanReviewRequired();

        String overallStatus = overallPlanningStatus(
                humanReview,
                riskLevel,
                performanceBand,
                efficiencyPercent);

        Color overallColor = planningColor(overallStatus);

        totalDemand.update(
                String.format("%,.0f units", forecastUnits),
                "Forecast for " + result.predictionMonth(),
                GuiTheme.DARK_GREEN);

        storageRisk.update(
                String.format("%s / %.1f%%", riskLevel, hotspotProbabilityPercent),
                "Depot " + result.hotspotPrediction().depotId(),
                riskColor(riskLevel, humanReview));

        efficiencyScore.update(
                String.format("%.1f%%", efficiencyPercent),
                displayBand,
                efficiencyColor(performanceBand, efficiencyPercent));

        reviewRequired.update(
                humanReview ? "YES" : "NO",
                humanReview ? "Manager review needed" : "Routine monitoring",
                humanReview ? GuiTheme.HIGH : GuiTheme.GOOD);

        planningStatus.update(
                overallStatus,
                "Executive readiness summary",
                overallColor);

        ExecutiveInsight insight = new ExecutiveInsight(
                "25-Day Next Month",
                "Combined outlook for " + result.predictionMonth(),
                String.format(
                        "Demand %,.0f | Storage %s | Efficiency %.1f%% | Review %s",
                        forecastUnits,
                        riskLevel,
                        efficiencyPercent,
                        humanReview ? "Required" : "Not Required"),
                overallStatus.toUpperCase(),
                String.format(
                        "For %s, expected demand is %,.0f units. Storage risk is %s at %.1f%% probability, "
                                + "and expected distribution efficiency is %.1f%% (%s). Overall planning status: %s.",
                        result.predictionMonth(),
                        forecastUnits,
                        riskLevel,
                        hotspotProbabilityPercent,
                        efficiencyPercent,
                        displayBand,
                        overallStatus),
                priorityAction(result),
                result.methodologicalWarning(),
                overallColor);

        updateInsight(insight);
    }

    void updateInsight(ExecutiveInsight insight) {
        switch (insight.module()) {
            case "Demand Forecast" -> demand.update(insight);
            case "Storage Hotspot" -> storage.update(insight);
            case "Distribution Efficiency" -> efficiency.update(insight);
            default -> combined.update(insight);
        }

        narrative.update(insight.narrative());
        action.update(insight.action());
        note.update(insight.note());

        revalidate();
        repaint();
    }

    private String priorityAction(NextMonthPredictionResult result) {
        if (result.hotspotPrediction().humanReviewRequired()) {
            return "Priority: verify depot capacity and inbound movements before approving next month's allocations.";
        }

        if ("NEEDS_ATTENTION".equals(result.efficiencyPrediction().performanceBand())) {
            return "Priority: revise delivery days, trips, and available stock before approving the plan.";
        }

        return "Priority: confirm the demand allocation and continue routine operational monitoring.";
    }

    private String overallPlanningStatus(
            boolean humanReview,
            String riskLevel,
            String performanceBand,
            double efficiencyPercent) {

        if (humanReview || isHighRisk(riskLevel)) {
            return "Executive review required";
        }

        if ("NEEDS_ATTENTION".equals(performanceBand) || efficiencyPercent < 70.0) {
            return "Revise distribution plan";
        }

        if (isMediumRisk(riskLevel)) {
            return "Storage watch";
        }

        return "Planning ready";
    }

    private Color planningColor(String status) {
        if (status == null) {
            return GuiTheme.MUTED;
        }

        String normalized = status.toLowerCase();

        if (normalized.contains("review")) {
            return GuiTheme.HIGH;
        }

        if (normalized.contains("revise") || normalized.contains("watch")) {
            return GuiTheme.WATCH;
        }

        return GuiTheme.GOOD;
    }

    private Color riskColor(String riskLevel, boolean humanReview) {
        if (humanReview || isHighRisk(riskLevel)) {
            return GuiTheme.HIGH;
        }

        if (isMediumRisk(riskLevel)) {
            return GuiTheme.WATCH;
        }

        return GuiTheme.GOOD;
    }

    private Color efficiencyColor(String performanceBand, double efficiencyPercent) {
        if ("NEEDS_ATTENTION".equals(performanceBand) || efficiencyPercent < 70.0) {
            return GuiTheme.HIGH;
        }

        if (efficiencyPercent < 85.0) {
            return GuiTheme.WATCH;
        }

        return GuiTheme.GOOD;
    }

    private boolean isHighRisk(String riskLevel) {
        return riskLevel != null && riskLevel.toUpperCase().contains("HIGH");
    }

    private boolean isMediumRisk(String riskLevel) {
        return riskLevel != null && riskLevel.toUpperCase().contains("MEDIUM");
    }

    private String formatBand(String value) {
        if (value == null || value.isBlank()) {
            return "Not classified";
        }

        return value.replace('_', ' ');
    }

    private static String escapeHtml(String value) {
        return value == null
                ? ""
                : value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static final class MetricCard extends JPanel {

        private final JLabel value = new JLabel("Waiting");
        private final JLabel detail = new JLabel("Generate prediction to update");

        private MetricCard(String title) {
            super(new BorderLayout(0, 6));

            GuiTheme.card(this);

            JLabel heading = new JLabel(title);
            heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
            heading.setForeground(GuiTheme.MUTED);

            value.setFont(new Font("Segoe UI", Font.BOLD, 17));
            value.setForeground(GuiTheme.DARK_GREEN);

            detail.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            detail.setForeground(GuiTheme.MUTED);

            add(heading, BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);
            add(detail, BorderLayout.SOUTH);
        }

        private void update(String mainValue, String explanation, Color color) {
            value.setText("<html>" + escapeHtml(mainValue) + "</html>");
            value.setForeground(color);

            detail.setText("<html>" + escapeHtml(explanation) + "</html>");
            detail.setToolTipText(explanation);

            setToolTipText("Updated " + TIME.format(Instant.now()));
        }
    }

    private static final class StorySection extends JPanel {

        private final String title;
        private final Color accent;
        private final JLabel message = new JLabel();

        private StorySection(String title, String initialText, Color accent) {
            super(new BorderLayout());

            this.title = title;
            this.accent = accent;

            GuiTheme.card(this);

            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                    BorderFactory.createEmptyBorder(7, 16, 7, 16)));

            setPreferredSize(new Dimension(900, 64));

            message.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            message.setVerticalAlignment(JLabel.TOP);

            add(message, BorderLayout.CENTER);
            update(initialText);
        }

        private void update(String body) {
            String safeBody = body == null || body.isBlank()
                    ? "No explanation was generated for this module."
                    : body;

            message.setText("<html><body style='width: 1060px;'>"
                    + "<b><font color='" + hex(accent) + "'>" + escapeHtml(title) + "</font></b><br>"
                    + "<font color='" + hex(GuiTheme.TEXT) + "'>" + escapeHtml(safeBody) + "</font>"
                    + "</body></html>");

            message.setToolTipText(safeBody);
        }
    }

    private static final class InsightCard extends JPanel {

        private final JLabel value = new JLabel("Waiting for prediction");
        private final JLabel status = new JLabel("NO INSIGHT YET");
        private final JLabel timestamp = new JLabel("Generate the module to update this card");

        private InsightCard(String title) {
            super(new BorderLayout(0, 8));

            GuiTheme.card(this);

            JLabel heading = new JLabel(title);
            heading.setFont(new Font("Segoe UI", Font.BOLD, 13));
            heading.setForeground(GuiTheme.MUTED);

            value.setFont(new Font("Segoe UI", Font.BOLD, 19));
            value.setForeground(GuiTheme.DARK_GREEN);

            status.setFont(new Font("Segoe UI", Font.BOLD, 12));
            status.setForeground(GuiTheme.MUTED);

            timestamp.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            timestamp.setForeground(GuiTheme.MUTED);

            add(heading, BorderLayout.NORTH);
            add(value, BorderLayout.CENTER);

            JPanel footer = new JPanel(new GridLayout(2, 1, 0, 2));
            footer.setOpaque(false);
            footer.add(status);
            footer.add(timestamp);

            add(footer, BorderLayout.SOUTH);
        }

        private void update(ExecutiveInsight insight) {
            value.setText("<html>" + escapeHtml(insight.value()) + "</html>");
            value.setForeground(insight.color());

            status.setText(insight.status());
            status.setForeground(insight.color());

            timestamp.setText("Updated " + TIME.format(insight.generatedAt()));

            setToolTipText(insight.headline());
        }
    }
}