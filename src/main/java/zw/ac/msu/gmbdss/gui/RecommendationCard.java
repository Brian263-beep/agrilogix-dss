package zw.ac.msu.gmbdss.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

final class RecommendationCard extends JPanel {
    private final JLabel headline = new JLabel("Recommendation result");
    private final JLabel value = new JLabel("No prediction generated yet");
    private final JLabel status = new JLabel("READY");
    private final JTextArea explanation = new JTextArea(
            "Enter operational information, then select Generate Recommendation.");

    RecommendationCard() {
        super(new BorderLayout(12, 10));
        GuiTheme.card(this);

        headline.setFont(new Font("Segoe UI", Font.BOLD, 14));
        headline.setForeground(GuiTheme.MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 27));
        value.setForeground(GuiTheme.DARK_GREEN);
        status.setFont(new Font("Segoe UI", Font.BOLD, 13));
        status.setForeground(Color.WHITE);
        status.setOpaque(true);
        status.setBackground(GuiTheme.MUTED);
        status.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        heading.add(headline, BorderLayout.WEST);
        heading.add(status, BorderLayout.EAST);

        explanation.setEditable(false);
        explanation.setLineWrap(true);
        explanation.setWrapStyleWord(true);
        explanation.setRows(3);
        explanation.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        explanation.setForeground(GuiTheme.TEXT);
        explanation.setBackground(GuiTheme.CARD);
        explanation.setBorder(null);

        add(heading, BorderLayout.NORTH);
        add(value, BorderLayout.CENTER);
        add(explanation, BorderLayout.SOUTH);
    }

    void showResult(RecommendationView result) {
        headline.setText(result.headline());
        value.setText(result.value());
        status.setText(result.status());
        status.setBackground(result.statusColor());
        explanation.setText(result.explanation());
    }

    void showBusy() {
        value.setText("Calculating...");
        status.setText("PLEASE WAIT");
        status.setBackground(GuiTheme.WATCH);
        explanation.setText("The saved machine-learning model is processing the supplied information.");
    }

    void showError(String message) {
        value.setText("Input needs attention");
        status.setText("ERROR");
        status.setBackground(GuiTheme.HIGH);
        explanation.setText(message);
    }
}
