package com.pms.ui.panels;

import com.pms.model.Activity;
import com.pms.service.DashboardService;
import com.pms.ui.Refreshable;
import com.pms.ui.components.EmptyStatePanel;
import com.pms.ui.components.StatCard;
import com.pms.util.DateUtils;
import com.pms.util.UITheme;
import com.pms.util.UIUtils;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

/**
 * Dashboard: KPI tiles, reminders and the recent activity log.
 * Every value is read from SQLite through {@link DashboardService}.
 */
public class DashboardPanel extends JPanel implements Refreshable {

    private final DashboardService service = new DashboardService();

    private final JPanel kpiGrid = new JPanel(new GridLayout(2, 4, 14, 14));
    private final JPanel activityList = new JPanel(new BorderLayout());
    private final JPanel remindersList = new JPanel(new BorderLayout());
    private final JLabel errorLabel = new JLabel();

    private final Color[] accents = {
            UITheme.PRIMARY, UITheme.SUCCESS, UITheme.INFO, new Color(0x7C, 0x3A, 0xED),
            UITheme.PRIMARY, UITheme.SUCCESS, UITheme.WARNING, UITheme.PRIMARY
    };

    private final StatCard[] cards = new StatCard[8];

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(UITheme.APP_BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UIUtils.header("Dashboard", "Live overview of the property office"), BorderLayout.WEST);
        errorLabel.setForeground(UITheme.ERROR);
        header.add(errorLabel, BorderLayout.EAST);
        JPanel overview = new JPanel(new BorderLayout(0, 16));
        overview.setOpaque(false);
        overview.add(header, BorderLayout.NORTH);
        add(overview, BorderLayout.NORTH);

        kpiGrid.setOpaque(false);
        for (int i = 0; i < cards.length; i++) {
            cards[i] = new StatCard("...", "...", "", accents[i]);
            kpiGrid.add(cards[i]);
        }

        overview.add(kpiGrid, BorderLayout.CENTER);

        activityList.setOpaque(false);
        remindersList.setOpaque(false);
        JPanel lower = new com.pms.ui.components.StretchWidthPanel(new BorderLayout(16, 0));
        lower.setOpaque(false);
        JPanel remindersCard = card("Reminders", remindersList);
        remindersCard.setPreferredSize(new Dimension(320, 230));
        lower.add(card("Recent Activity", activityList), BorderLayout.CENTER);
        lower.add(remindersCard, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(lower);
        scroll.setBorder(null);
        scroll.setBackground(UITheme.APP_BACKGROUND);
        scroll.getViewport().setBackground(UITheme.APP_BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setOpaque(false);
        wrap.add(UIUtils.sectionTitle(title), BorderLayout.NORTH);

        JPanel inner = new JPanel(new BorderLayout());
        inner.setBackground(UITheme.CARD);
        inner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        inner.add(content, BorderLayout.CENTER);
        wrap.add(inner, BorderLayout.CENTER);
        return wrap;
    }

    // -------------------------------------------------------------- data load

    @Override
    public void onPageShown() {
        reload();
    }

    /** Development helper used by the screenshot harness. */
    public String debugKpis() {
        StringBuilder sb = new StringBuilder();
        for (StatCard c : cards) {
            if (c != null) {
                sb.append(c.debug()).append(" | ");
            }
        }
        sb.append(" gridWidth=").append(kpiGrid.getWidth())
                .append(" gridHeight=").append(kpiGrid.getHeight())
                .append(" card0=").append(cards[0] == null ? "?" : cards[0].getWidth() + "x" + cards[0].getHeight()
                + " pref=" + cards[0].getPreferredSize());
        return sb.toString();
    }

    public void reload() {
        try {
            errorLabel.setText("");
            List<DashboardService.Stat> stats = service.kpis();
            for (int i = 0; i < cards.length && i < stats.size(); i++) {
                DashboardService.Stat s = stats.get(i);
                cards[i].setLabel(s.label());
                cards[i].setValue(s.value());
                cards[i].setHint(s.hint());
            }

            loadActivity();
            loadReminders();
        } catch (SQLException e) {
            errorLabel.setText("Dashboard data could not be loaded.");
            System.err.println("Dashboard load failed: " + e.getMessage());
        }
    }

    private void loadActivity() throws SQLException {
        activityList.removeAll();
        List<Activity> list = service.recentActivity(7);
        if (list.isEmpty()) {
            activityList.add(new EmptyStatePanel("No activity yet",
                    "Actions such as adding a property or receiving a payment appear here."));
            activityList.revalidate();
            activityList.repaint();
            return;
        }
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new javax.swing.BoxLayout(rows, javax.swing.BoxLayout.Y_AXIS));
        for (Activity a : list) {
            rows.add(activityRow(a));
            rows.add(javax.swing.Box.createVerticalStrut(4));
        }
        activityList.add(rows, BorderLayout.NORTH);
        activityList.revalidate();
        activityList.repaint();
    }

    private JPanel activityRow(Activity a) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));

        JLabel dot = new JLabel("\u2022");
        dot.setFont(UITheme.bold(16));
        dot.setForeground(UITheme.PRIMARY);
        p.add(dot, BorderLayout.WEST);

        JPanel text = new JPanel(new BorderLayout(0, 2));
        text.setOpaque(false);
        JLabel msg = new JLabel(a.getMessage());
        msg.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        msg.setForeground(UITheme.TEXT);
        msg.setToolTipText(a.getMessage());
        JLabel when = new JLabel(relativeTime(a.getCreatedDate()));
        when.setFont(UITheme.regular(UITheme.SIZE_TINY));
        when.setForeground(UITheme.TEXT_SECONDARY);
        text.add(msg, BorderLayout.NORTH);
        text.add(when, BorderLayout.SOUTH);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    private void loadReminders() throws SQLException {
        remindersList.removeAll();
        List<DashboardService.Reminder> list = service.reminders();
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new javax.swing.BoxLayout(rows, javax.swing.BoxLayout.Y_AXIS));
        for (DashboardService.Reminder r : list) {
            rows.add(reminderRow(r));
            rows.add(javax.swing.Box.createVerticalStrut(8));
        }
        remindersList.add(rows, BorderLayout.NORTH);
        remindersList.revalidate();
        remindersList.repaint();
    }

    private JPanel reminderRow(DashboardService.Reminder r) {
        Color tone = switch (r.tone()) {
            case "warning" -> UITheme.WARNING;
            case "success" -> UITheme.SUCCESS;
            case "error" -> UITheme.ERROR;
            default -> UITheme.INFO;
        };
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));

        JLabel marker = new JLabel();
        marker.setOpaque(true);
        marker.setBackground(tone);
        marker.setPreferredSize(new java.awt.Dimension(6, 6));
        marker.setMaximumSize(new java.awt.Dimension(6, 6));

        JLabel text = new JLabel("<html><body style='width:248px'>" + escape(r.text()) + "</body></html>");
        text.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        text.setForeground(UITheme.TEXT);

        p.add(marker, BorderLayout.WEST);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
    }

    /** "2 hours ago", "Yesterday", or the date itself. */
    private String relativeTime(String dbDateTime) {
        if (dbDateTime == null || dbDateTime.isBlank()) {
            return "";
        }
        try {
            java.time.LocalDateTime then = java.time.LocalDateTime.parse(dbDateTime, DateUtils.DB_DATETIME);
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            long minutes = java.time.Duration.between(then, now).toMinutes();
            if (minutes < 1) {
                return "Just now";
            }
            if (minutes < 60) {
                return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
            }
            long hours = minutes / 60;
            if (hours < 24) {
                return hours + (hours == 1 ? " hour ago" : " hours ago");
            }
            long days = hours / 24;
            if (days == 1) {
                return "Yesterday";
            }
            if (days < 30) {
                return days + " days ago";
            }
            return then.toLocalDate().format(DateUtils.DISPLAY);
        } catch (RuntimeException e) {
            return dbDateTime;
        }
    }
}
