package com.pms;

import com.pms.config.AppConfig;
import com.pms.database.DatabaseInitializer;
import com.pms.database.DemoDataSeeder;
import com.pms.model.User;
import com.pms.ui.LoginFrame;
import com.pms.ui.MainFrame;
import com.pms.ui.panels.DashboardPanel;
import com.pms.ui.panels.OwnersPanel;
import com.pms.ui.panels.PaymentsPanel;
import com.pms.ui.panels.PropertiesPanel;
import com.pms.ui.panels.RepairsPanel;
import com.pms.ui.panels.ReportsPanel;
import com.pms.ui.panels.RentPanel;
import com.pms.ui.panels.RentersPanel;
import com.pms.ui.panels.SalesPanel;
import com.pms.ui.panels.SettingsPanel;
import com.pms.util.UITheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.SQLException;

/**
 * Application entry point.
 *
 * Usage:
 *   java -jar property-management-system.jar            -> start the desktop application
 *   java -jar property-management-system.jar --init-db  -> only create/seed the database (no window)
 */
public final class Main {

    private static LoginFrame loginFrame;
    private static MainFrame mainFrame;
    private static DashboardPanel dashboardPanel;

    private Main() {
    }

    public static void main(String[] args) {
        boolean initOnly = args.length > 0 && "--init-db".equalsIgnoreCase(args[0]);

        try {
            DatabaseInitializer.initialize();
            DemoDataSeeder.ensureDefaultUser();
            DemoDataSeeder.seed();
        } catch (SQLException e) {
            System.err.println("Database setup failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
            return;
        }

        if (initOnly) {
            System.out.println("Database ready: " + AppConfig.databaseFile());
            return;
        }

        UITheme.applyDefaults();
        SwingUtilities.invokeLater(Main::showLogin);
    }

    /** Shows the SQLite-backed login window. */
    private static void showLogin() {
        loginFrame = new LoginFrame();
        loginFrame.setOnLoginSuccess(Main::onLoginSuccess);
        loginFrame.bindActions();
        loginFrame.setVisible(true);
    }

    private static void onLoginSuccess(User user) {
        loginFrame = null;
        mainFrame = buildMainFrame(user);
        mainFrame.setOnLogout(Main::onLogout);
        mainFrame.setVisible(true);
        mainFrame.navigate("dashboard");
    }

    /** Builds the full application window (used by the login callback and by UI checks). */
    public static MainFrame buildMainFrame(User user) {
        MainFrame frame = new MainFrame();
        frame.setLoggedInUser(user);
        String actor = user.getFullName();

        DashboardPanel dashboard = new DashboardPanel();
        dashboardPanel = dashboard;
        SettingsPanel settings = new SettingsPanel();
        settings.setLogoutHandler(frame::logout);
        settings.setStaffName(actor);

        frame.register("dashboard", "Dashboard", dashboard);
        frame.register("properties", "Properties", new PropertiesPanel(actor));
        frame.register("owners", "Owners", new OwnersPanel(actor));
        frame.register("renters", "Renters", new RentersPanel(actor));
        frame.register("rent", "Rent", new RentPanel(actor));
        frame.register("sales", "Sales", new SalesPanel(actor));
        frame.register("payments", "Payments", new PaymentsPanel(actor));
        frame.register("repairs", "Repairs", new RepairsPanel(actor));
        frame.register("reports", "Reports", new ReportsPanel(actor));
        frame.register("settings", "Settings", settings);

        // Every module of the sidebar is built and enabled.
        frame.sidebar().enableItems(new boolean[]{
                true, true, true, true, true, true, true, true, true, true});
        return frame;
    }

    private static void onLogout() {
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        showLogin();
    }

    /** Used by dialogs when something unexpected fails. */
    public static void showError(java.awt.Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Something went wrong",
                JOptionPane.ERROR_MESSAGE);
    }

    /** Development helper - the dashboard instance of the current window. */
    public static DashboardPanel dashboardPanel() {
        return dashboardPanel;
    }
}
