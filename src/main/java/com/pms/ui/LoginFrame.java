package com.pms.ui;

import com.pms.config.AppConfig;
import com.pms.model.User;
import com.pms.service.AuthService;
import com.pms.ui.components.RoundedBorder;
import com.pms.ui.components.StyledButton;
import com.pms.util.UITheme;
import com.pms.util.UIUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

/**
 * SQLite-backed login window.
 *
 * Left side: dark brand panel.
 * Right side: username + password form with inline error message.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");
    private final StyledButton loginButton = StyledButton.primary("Sign in");
    private Consumer<User> onLoginSuccess;

    public LoginFrame() {
        super(AppConfig.APP_NAME + " - Sign in");
        buildUi();
    }

    public void setOnLoginSuccess(Consumer<User> onLoginSuccess) {
        this.onLoginSuccess = onLoginSuccess;
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 560));
        setUndecorated(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.CARD);
        root.add(brandPanel(), BorderLayout.WEST);
        root.add(formPanel(), BorderLayout.CENTER);
        setContentPane(root);

        getRootPane().setDefaultButton(loginButton);
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        getRootPane().getActionMap().put("cancel", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                passwordField.setText("");
            }
        });

        pack();
        setSize(920, 560);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------- brand side

    private JPanel brandPanel() {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(360, 100));
        p.setBackground(UITheme.SIDEBAR);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(48, 40, 48, 40));

        JLabel mark = new JLabel("PO");
        mark.setOpaque(true);
        mark.setBackground(UITheme.PRIMARY);
        mark.setForeground(Color.WHITE);
        mark.setFont(UITheme.bold(18));
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setPreferredSize(new Dimension(48, 48));
        mark.setMaximumSize(new Dimension(48, 48));
        mark.setAlignmentX(LEFT_ALIGNMENT);
        mark.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));

        JLabel title = new JLabel("<html>Property Management<br>System</html>");
        title.setFont(UITheme.bold(21));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Offline desktop application for a small");
        subtitle.setFont(UITheme.regular(UITheme.SIZE_BASE));
        subtitle.setForeground(UITheme.SIDEBAR_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle2 = new JLabel("property management office.");
        subtitle2.setFont(UITheme.regular(UITheme.SIZE_BASE));
        subtitle2.setForeground(UITheme.SIDEBAR_TEXT);
        subtitle2.setAlignmentX(LEFT_ALIGNMENT);

        p.add(mark);
        p.add(Box.createVerticalStrut(24));
        p.add(title);
        p.add(Box.createVerticalStrut(10));
        p.add(subtitle);
        p.add(subtitle2);
        p.add(Box.createVerticalStrut(32));

        for (String line : new String[]{
                "Properties, owners and renters",
                "Rent agreements, payments and sales",
                "Repairs, reports and dashboard"}) {
            JLabel l = bullet(line);
            p.add(l);
            p.add(Box.createVerticalStrut(12));
        }

        p.add(Box.createVerticalGlue());

        JLabel version = new JLabel(AppConfig.APP_VERSION + "  -  works without internet");
        version.setFont(UITheme.regular(UITheme.SIZE_TINY));
        version.setForeground(new Color(0x6B, 0x72, 0x80));
        version.setAlignmentX(LEFT_ALIGNMENT);
        p.add(version);
        return p;
    }

    private JLabel bullet(String text) {
        JLabel l = new JLabel("\u2022  " + text);
        l.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        l.setForeground(new Color(0xD1, 0xD5, 0xDB));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    // -------------------------------------------------------------- form side

    private JPanel formPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(UITheme.CARD);

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(UITheme.CARD);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UITheme.CARD);
        form.setMaximumSize(new Dimension(420, Integer.MAX_VALUE));
        GridBagConstraints c = UIUtils.formConstraints();

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(UITheme.bold(24));
        heading.setForeground(UITheme.TEXT);

        JLabel hint = new JLabel("Sign in with your staff account.");
        hint.setFont(UITheme.regular(UITheme.SIZE_BASE));
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JLabel userLabel = fieldLabel("Username");
        JLabel passLabel = fieldLabel("Password");

        styleField(usernameField);
        styleField(passwordField);

        errorLabel.setFont(UITheme.bold(UITheme.SIZE_SMALL));
        errorLabel.setForeground(UITheme.ERROR);
        errorLabel.setPreferredSize(new Dimension(10, 20));

        loginButton.setPreferredSize(new Dimension(360, 42));
        loginButton.setFont(UITheme.bold(14));

        JLabel demo = new JLabel("Demo account:  admin  /  admin123");
        demo.setFont(UITheme.regular(UITheme.SIZE_TINY));
        demo.setForeground(UITheme.TEXT_SECONDARY);

        int row = 0;
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = row++;
        gc.anchor = GridBagConstraints.LINE_START;
        gc.insets = new java.awt.Insets(0, 0, 6, 0);
        form.add(heading, gc);

        gc.gridy = row++;
        gc.insets = new java.awt.Insets(0, 0, 26, 0);
        form.add(hint, gc);

        gc.gridy = row++;
        gc.insets = new java.awt.Insets(0, 0, 6, 0);
        form.add(userLabel, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new java.awt.Insets(0, 0, 16, 0);
        form.add(usernameField, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.NONE;
        gc.insets = new java.awt.Insets(0, 0, 6, 0);
        form.add(passLabel, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new java.awt.Insets(0, 0, 8, 0);
        form.add(passwordField, gc);

        gc.gridy = row++;
        gc.insets = new java.awt.Insets(0, 0, 14, 0);
        form.add(errorLabel, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(loginButton, gc);

        gc.gridy = row++;
        gc.fill = GridBagConstraints.NONE;
        gc.insets = new java.awt.Insets(18, 0, 0, 0);
        form.add(demo, gc);

        center.add(form);
        outer.add(center, BorderLayout.CENTER);
        return outer;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.bold(UITheme.SIZE_SMALL));
        l.setForeground(UITheme.TEXT);
        return l;
    }

    private void styleField(javax.swing.JTextField field) {
        field.setFont(UITheme.regular(14));
        field.setPreferredSize(new Dimension(360, 42));
        field.setBorder(BorderFactory.createCompoundBorder(
                RoundedBorder.create(UITheme.BORDER, 8),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
    }

    // ---------------------------------------------------------------- actions

    public void attemptLogin() {
        errorLabel.setText(" ");
        loginButton.setEnabled(false);
        try {
            char[] pwd = passwordField.getPassword();
            AuthService.Result result = authService.login(usernameField.getText(), new String(pwd));
            java.util.Arrays.fill(pwd, '\0');

            if (result.success()) {
                User user = result.getUser();
                if (onLoginSuccess != null) {
                    onLoginSuccess.accept(user);
                }
                dispose();
            } else {
                errorLabel.setText(result.getError());
                passwordField.setText("");
                passwordField.requestFocusInWindow();
            }
        } finally {
            loginButton.setEnabled(true);
        }
    }

    /** Wires the button and Enter key. Called once after construction. */
    public void bindActions() {
        loginButton.addActionListener(e -> attemptLogin());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> attemptLogin());
        usernameField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    attemptLogin();
                }
            }
        });
    }

    /** Optional small logo image (not used - the mark is text based). */
    public void setIconImageIfAvailable(Image image) {
        if (image != null) {
            setIconImage(image);
        }
    }

    public Font defaultFont() {
        return UITheme.regular(UITheme.SIZE_BASE);
    }
}
