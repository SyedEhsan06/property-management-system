package com.pms.ui.components;

import com.pms.util.UITheme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Tiny hand-drawn icons for the sidebar (no icon library, no images).
 * Every icon is painted inside a 18x18 box.
 */
public final class SidebarIcon {

    private SidebarIcon() {
    }

    public static void paint(String key, Graphics2D g, int x, int y, Color colour) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(x, y);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(colour);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (key) {
            case "dashboard" -> dashboard(g2);
            case "properties" -> properties(g2);
            case "owners", "renters" -> person(g2);
            case "rent" -> document(g2);
            case "sales" -> tag(g2);
            case "payments" -> rupee(g2);
            case "repairs" -> tool(g2);
            case "reports" -> bars(g2);
            case "settings" -> gear(g2);
            default -> square(g2);
        }
        g2.dispose();
    }

    private static void dashboard(Graphics2D g) {
        g.fillRect(1, 1, 6, 6);
        g.fillRect(11, 1, 6, 6);
        g.fillRect(1, 11, 6, 6);
        g.fillRect(11, 11, 6, 6);
    }

    private static void properties(Graphics2D g) {
        g.drawLine(2, 9, 9, 2);
        g.drawLine(9, 2, 16, 9);
        g.drawRect(4, 9, 10, 7);
        g.drawLine(8, 16, 8, 12);
        g.drawLine(8, 12, 11, 12);
        g.drawLine(11, 12, 11, 16);
    }

    private static void person(Graphics2D g) {
        g.drawOval(5, 1, 8, 8);
        g.drawArc(1, 10, 16, 12, 0, 180);
    }

    private static void document(Graphics2D g) {
        g.drawRect(3, 1, 12, 16);
        g.drawLine(6, 6, 12, 6);
        g.drawLine(6, 9, 12, 9);
        g.drawLine(6, 12, 10, 12);
    }

    private static void tag(Graphics2D g) {
        g.drawLine(2, 9, 9, 2);
        g.drawLine(9, 2, 16, 9);
        g.drawLine(16, 9, 9, 16);
        g.drawLine(9, 16, 2, 9);
        g.fillOval(6, 6, 3, 3);
    }

    private static void rupee(Graphics2D g) {
        g.drawOval(1, 1, 16, 16);
        g.drawLine(6, 5, 12, 5);
        g.drawLine(6, 8, 12, 8);
        g.drawLine(6, 5, 12, 12);
        g.drawLine(6, 12, 12, 5);
    }

    private static void tool(Graphics2D g) {
        g.drawOval(2, 2, 8, 8);
        g.drawLine(8, 8, 16, 16);
        g.drawLine(4, 12, 7, 15);
        g.drawLine(7, 15, 10, 14);
        g.drawLine(10, 14, 11, 11);
    }

    private static void bars(Graphics2D g) {
        g.drawLine(2, 17, 17, 17);
        g.fillRect(3, 9, 3, 8);
        g.fillRect(8, 5, 3, 12);
        g.fillRect(13, 11, 3, 6);
    }

    private static void gear(Graphics2D g) {
        g.drawOval(5, 5, 8, 8);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            int cx = 9, cy = 9;
            int x1 = (int) (cx + Math.cos(a) * 6);
            int y1 = (int) (cy + Math.sin(a) * 6);
            int x2 = (int) (cx + Math.cos(a) * 8);
            int y2 = (int) (cy + Math.sin(a) * 8);
            g.drawLine(x1, y1, x2, y2);
        }
    }

    private static void square(Graphics2D g) {
        g.drawRect(3, 3, 12, 12);
    }
}
