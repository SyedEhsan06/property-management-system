package com.pms.ui;

import com.pms.model.User;
import com.pms.service.AuthService;
import com.pms.ui.components.Sidebar;
import com.pms.ui.components.TopBar;
import com.pms.util.UITheme;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The single main window.
 *
 * Layout:  Sidebar | (TopBar / CardLayout content)
 *
 * Navigation never creates a new JFrame - every module is a JPanel that is
 * swapped through a CardLayout.
 */
public class MainFrame extends JFrame {

    private final Sidebar sidebar = new Sidebar();
    private final TopBar topBar = new TopBar();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final AuthService authService = new AuthService();

    private User currentUser;
    private Runnable onLogout;

    /** One registered module screen. */
    private static final class Page {
        final String title;
        final JComponent component;

        Page(String title, JComponent component) {
            this.title = title;
            this.component = component;
        }
    }

    public MainFrame() {
        super(com.pms.config.AppConfig.APP_NAME);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(1100, 720));
        java.awt.Rectangle max = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        setSize(Math.min(1400, Math.max(1100, max.width - 60)),
                Math.min(860, Math.max(720, max.height - 60)));
        setLocationRelativeTo(null);

        content.setBackground(UITheme.APP_BACKGROUND);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UITheme.APP_BACKGROUND);
        center.add(topBar, BorderLayout.NORTH);
        center.add(content, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.APP_BACKGROUND);
        root.add(sidebar, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        setContentPane(root);

        sidebar.setNavigator(this::navigate);
        sidebar.setLogoutHandler(this::logout);
    }

    // -------------------------------------------------------------- lifecycle

    public void setLoggedInUser(User user) {
        this.currentUser = user;
        sidebar.setLoggedInUser(user.getFullName());
        topBar.setStaffName(user.getFullName());
    }

    public void setOnLogout(Runnable onLogout) {
        this.onLogout = onLogout;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    /** Exposed so Main can enable/disable sidebar entries while modules are added. */
    public Sidebar sidebar() {
        return sidebar;
    }

    public String currentStaffName() {
        return currentUser == null ? "Staff" : currentUser.getFullName();
    }

    // ------------------------------------------------------------- navigation

    /** Registers a module. The first registered page becomes the start page. */
    public void register(String key, String title, JComponent component) {
        pages.put(key, new Page(title, component));
        content.add(component, key);
    }

    public void showStartPage() {
        navigate("dashboard");
    }

    public void navigate(String key) {
        Page page = pages.get(key);
        if (page == null) {
            return;
        }
        cardLayout.show(content, key);
        sidebar.setActive(key);
        topBar.setPageTitle(page.title);
        if (page.component instanceof Refreshable refreshable) {
            refreshable.onPageShown();
        }
    }

    /** Refreshes whichever module is on screen. */
    public void refreshCurrentPage() {
        Page page = pages.get(sidebar.activeKey());
        if (page != null && page.component instanceof Refreshable refreshable) {
            refreshable.onPageShown();
        }
    }

    public void logout() {
        authService.logout(currentUser);
        currentUser = null;
        if (onLogout != null) {
            onLogout.run();
        }
    }
}
