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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

final class ExecutiveDashboardPanel extends JPanel {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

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
                "A consolidated management view that updates when any DSS prediction module is generated.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(GuiTheme.MUTED);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 2, 14, 14));
        cards.add(combined);
        cards.add(demand);
        cards.add(storage);
        cards.add(efficiency);

        JPanel centre = new JPanel(new BorderLayout(0, 18));
        centre.add(cards, BorderLayout.NORTH);
        JPanel stories = new JPanel(new GridLayout(3, 1, 0, 8));
        stories.add(narrative);
        stories.add(action);
        stories.add(note);
        centre.add(stories, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);
    }

    void update(NextMonthPredictionResult result) {
        ExecutiveInsight insight = new ExecutiveInsight(
                "25-Day Next Month",
                "Combined outlook for " + result.predictionMonth(),
                String.format(
                        "Demand %,.0f | Storage %s | Efficiency %.1f%%",
                        result.demandForecast().forecastUnits(),
                        result.hotspotPrediction().riskLevel(),
                        result.efficiencyPrediction().predictedEfficiencyPercent()),
                result.hotspotPrediction().humanReviewRequired()
                        ? "EXECUTIVE REVIEW"
                        : "PLANNING READY",
                String.format(
                        "For %s, expected demand is %,.0f units. Storage risk is %s at %.1f%% probability, "
                                + "and expected distribution efficiency is %.1f%% (%s).",
                        result.predictionMonth(),
                        result.demandForecast().forecastUnits(),
                        result.hotspotPrediction().riskLevel(),
                        result.hotspotPrediction().hotspotProbability() * 100.0,
                        result.efficiencyPrediction().predictedEfficiencyPercent(),
                        result.efficiencyPrediction().performanceBand().replace('_', ' ')),
                priorityAction(result),
                result.methodologicalWarning(),
                result.hotspotPrediction().humanReviewRequired() ? GuiTheme.HIGH : GuiTheme.GOOD);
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

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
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
            value.setText("<html>" + insight.value() + "</html>");
            value.setForeground(insight.color());
            status.setText(insight.status());
            status.setForeground(insight.color());
            timestamp.setText("Updated " + TIME.format(insight.generatedAt()));
            setToolTipText(insight.headline());
        }
    }
}
