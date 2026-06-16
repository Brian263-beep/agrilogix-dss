package zw.ac.msu.gmbdss.gui;

import java.awt.Color;
import java.time.Instant;

record ExecutiveInsight(
        String module,
        String headline,
        String value,
        String status,
        String narrative,
        String action,
        String note,
        Color color,
        Instant generatedAt) {

    ExecutiveInsight(
            String module,
            String headline,
            String value,
            String status,
            String narrative,
            String action,
            String note,
            Color color) {
        this(module, headline, value, status, narrative, action, note, color, Instant.now());
    }
}
