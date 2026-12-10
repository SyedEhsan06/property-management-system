package com.pms.ui.panels;

import com.pms.config.AppConfig;
import com.pms.service.SettingsService;
import com.pms.ui.Refreshable;
import com.pms.ui.components.StyledButton;
import com.pms.util.NumberUtils;
import com.pms.util.UITheme;
import com.pms.util.UIUtils;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;

/**
 * Settings - deliberately small: application details, the database file
 * location, "Reset demo data" and Logout.
 */
public class SettingsPanel extends JPanel implements Refreshable {

    private final SettingsService service = new SettingsService();
    private Runnable logoutHandler;
    private String staffName = "Staff";

    private final JLabel staffValue = labelValue("Staff");
    private final JLabel dbValue = labelValue(AppConfig.databaseFile().toString());

    public SettingsPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(UITheme.APP_BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        add(UIUtils.header("Settings", "Application details and simple actions"), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new javax.swing.BoxLayout(body, javax.swing.BoxLayout.Y_AXIS));
        body.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JPanel details = detailsCard();
        details.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, details.getPreferredSize().height + 40));
        details.setAlignmentX(LEFT_ALIGNMENT);

        JPanel actions = actionsCard();
        actions.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, actions.getPreferredSize().height + 60));
        actions.setAlignmentX(LEFT_ALIGNMENT);

        body.add(details);
        body.add(javax.swing.Box.createVerticalStrut(16));
        body.add(actions);
        body.add(javax.swing.Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setBackground(UITheme.APP_BACKGROUND);
        scroll.getViewport().setBackground(UITheme.APP_BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel detailsCard() {
        JPanel card = UIUtils.card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(UIUtils.sectionTitle("Application"), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints c = UIUtils.formConstraints();

        int row = 0;
        addRow(grid, c, row++, "Application name", AppConfig.APP_NAME);
        addRow(grid, c, row++, "Version", AppConfig.APP_VERSION);
        addRow(grid, c, row++, "Technology", "Java + Swing + JDBC + SQLite (offline)");
        addRow(grid, c, row++, "Logged-in staff", staffValue);
        addRow(grid, c, row, "Database file", dbValue);
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private void addRow(JPanel grid, GridBagConstraints base, int row, String key, JLabel value) {
        JLabel k = new JLabel(key);
        k.setFont(UITheme.regular(UITheme.SIZE_BASE));
        k.setForeground(UITheme.TEXT_SECONDARY);

        GridBagConstraints c = (GridBagConstraints) base.clone();
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new java.awt.Insets(7, 0, 7, 20);
        grid.add(k, c);

        GridBagConstraints c2 = (GridBagConstraints) base.clone();
        c2.gridx = 1;
        c2.gridy = row;
        c2.weightx = 1;
        c2.fill = GridBagConstraints.HORIZONTAL;
        c2.anchor = GridBagConstraints.LINE_START;
        c2.insets = new java.awt.Insets(7, 0, 7, 0);
        grid.add(value, c2);
    }

    private void addRow(JPanel grid, GridBagConstraints c, int row, String key, String value) {
        addRow(grid, c, row, key, labelValue(value));
    }

    private JPanel actionsCard() {
        JPanel card = UIUtils.card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(UIUtils.sectionTitle("Actions"), BorderLayout.NORTH);

        JPanel text = new JPanel(new BorderLayout(0, 6));
        text.setOpaque(false);
        JLabel about = new JLabel("<html><body style='width:560px'>"
                + "<b>Reset demo data</b> removes every property, owner, renter, rent, payment, sale, "
                + "repair and activity, then puts the original fictional demo records back. "
                + "Your login account is not removed. This cannot be undone.</body></html>");
        about.setFont(UITheme.regular(UITheme.SIZE_BASE));
        about.setForeground(UITheme.TEXT_SECONDARY);
        text.add(about, BorderLayout.NORTH);
        card.add(text, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        StyledButton reset = StyledButton.danger("Reset demo data");
        StyledButton logout = StyledButton.secondary("Logout");
        reset.addActionListener(e -> confirmReset());
        logout.addActionListener(e -> {
            if (logoutHandler != null) {
                logoutHandler.run();
            }
        });
        buttons.add(reset);
        buttons.add(logout);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private void confirmReset() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete all records and restore the original demo data?\n\n"
                        + "This cannot be undone.",
                "Reset demo data",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.resetDemoData();
            JOptionPane.showMessageDialog(this,
                    "Demo data has been restored. Open the Dashboard to see it.",
                    "Reset complete",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Unable to reset the demo data. Please try again.",
                    "Reset failed",
                    JOptionPane.ERROR_MESSAGE);
            System.err.println("Reset failed: " + ex.getMessage());
        }
    }

    private static JLabel labelValue(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.bold(UITheme.SIZE_BASE));
        l.setForeground(UITheme.TEXT);
        return l;
    }

    public void setLogoutHandler(Runnable logoutHandler) {
        this.logoutHandler = logoutHandler;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
        staffValue.setText(staffName);
    }

    @Override
    public void onPageShown() {
        staffValue.setText(staffName);
        dbValue.setText(AppConfig.databaseFile().toString());
    }
}
