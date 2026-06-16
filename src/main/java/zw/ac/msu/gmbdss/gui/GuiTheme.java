package zw.ac.msu.gmbdss.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Font;

final class GuiTheme {
    static final Color GREEN = new Color(22, 92, 62);
    static final Color DARK_GREEN = new Color(14, 62, 43);
    static final Color GOLD = new Color(218, 165, 32);
    static final Color BACKGROUND = new Color(244, 247, 245);
    static final Color CARD = Color.WHITE;
    static final Color TEXT = new Color(31, 41, 38);
    static final Color MUTED = new Color(92, 105, 100);
    static final Color HIGH = new Color(177, 47, 47);
    static final Color WATCH = new Color(181, 121, 24);
    static final Color GOOD = new Color(30, 122, 77);

    private GuiTheme() {
    }

    static void install() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Table.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("TableHeader.font", new Font("Segoe UI", Font.BOLD, 13));
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 13));
        UIManager.put("TabbedPane.font", new Font("Segoe UI", Font.BOLD, 14));
    }

    static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(216, 224, 219)),
                BorderFactory.createEmptyBorder(18, 18, 18, 18));
    }

    static void primaryButton(JButton button) {
        button.setUI(new BasicButtonUI());
        button.setBackground(GREEN);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.setOpaque(true);
    }

    static void secondaryButton(JButton button) {
        button.setUI(new BasicButtonUI());
        button.setBackground(Color.WHITE);
        button.setForeground(DARK_GREEN);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GREEN),
                BorderFactory.createEmptyBorder(9, 17, 9, 17)));
        button.setOpaque(true);
    }

    static void card(JComponent component) {
        component.setBackground(CARD);
        component.setBorder(cardBorder());
    }
}
