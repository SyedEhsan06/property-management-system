package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;
import java.util.HashMap;
import java.util.Map;

/**
 * Small pill that shows a status such as "Available" or "Paid".
 * Colours are picked automatically from the status text.
 */
public class StatusBadge extends JLabel {

    private static final Map<String, Color[]> PALETTE = new HashMap<>();

    static {
        register("Available", UITheme.SUCCESS, UITheme.SUCCESS_SOFT);
        register("Active", UITheme.SUCCESS, UITheme.SUCCESS_SOFT);
        register("Paid", UITheme.SUCCESS, UITheme.SUCCESS_SOFT);
        register("Completed", UITheme.SUCCESS, UITheme.SUCCESS_SOFT);

        register("Rented", UITheme.INFO, UITheme.INFO_SOFT);
        register("Assigned", UITheme.INFO, UITheme.INFO_SOFT);
        register("In Progress", UITheme.INFO, UITheme.INFO_SOFT);
        register("Reserved", UITheme.INFO, UITheme.INFO_SOFT);

        register("Pending", UITheme.WARNING, UITheme.WARNING_SOFT);
        register("Open", UITheme.WARNING, UITheme.WARNING_SOFT);
        register("Under Repair", UITheme.WARNING, UITheme.WARNING_SOFT);
        register("Partly Paid", UITheme.WARNING, UITheme.WARNING_SOFT);
        register("Expired", UITheme.WARNING, UITheme.WARNING_SOFT);

        register("Failed", UITheme.ERROR, UITheme.ERROR_SOFT);
        register("Cancelled", UITheme.ERROR, UITheme.ERROR_SOFT);
        register("Terminated", UITheme.ERROR, UITheme.ERROR_SOFT);
        register("Urgent", UITheme.ERROR, UITheme.ERROR_SOFT);
        register("High", UITheme.ERROR, UITheme.ERROR_SOFT);

        register("Sold", new Color(0x7C, 0x3A, 0xED), new Color(0xF5, 0xF3, 0xFF));
        register("Refunded", new Color(0x7C, 0x3A, 0xED), new Color(0xF5, 0xF3, 0xFF));
        register("Medium", UITheme.WARNING, UITheme.WARNING_SOFT);
        register("Low", UITheme.TEXT_SECONDARY, UITheme.NEUTRAL_SOFT);
    }

    private static void register(String status, Color text, Color background) {
        PALETTE.put(status.toLowerCase(), new Color[]{text, background});
    }

    public StatusBadge(String status) {
        super(status == null ? "" : status);
        setFont(UITheme.bold(UITheme.SIZE_TINY));
        setOpaque(true);
        setHorizontalAlignment(JLabel.CENTER);
        Color[] colours = PALETTE.getOrDefault(
                (status == null ? "" : status).toLowerCase(),
                new Color[]{UITheme.TEXT_SECONDARY, UITheme.NEUTRAL_SOFT});
        setForeground(colours[0]);
        setBackground(colours[1]);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mix(colours[0], colours[1], 0.35f)),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        setPreferredSize(new java.awt.Dimension(
                Math.max(72, getPreferredSize().width), 24));
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() * t + b.getRed() * (1 - t)),
                (int) (a.getGreen() * t + b.getGreen() * (1 - t)),
                (int) (a.getBlue() * t + b.getBlue() * (1 - t)));
    }

    /** Convenience: a badge that shows nothing for a blank status. */
    public static StatusBadge of(String status) {
        return new StatusBadge(status);
    }
}
