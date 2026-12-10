package com.pms;

import com.pms.model.User;
import com.pms.ui.MainFrame;
import com.pms.util.UITheme;

import javax.swing.JLabel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Development helper: walks every page of the application and reports
 * components that are cut off (text wider than the box) or that collapsed to
 * zero size - the kind of problem that is easy to miss by eye.
 *
 * Run with:
 *   java -cp target/classes:target/test-classes:$(cat cp.txt) com.pms.LayoutAudit
 */
public final class LayoutAudit {

    private static final Pattern HTML_WRAP = Pattern.compile("width:\\s*(\\d+)px");

    private LayoutAudit() {
    }

    public static void main(String[] args) throws Exception {
        UITheme.applyDefaults();
        User user = new User(1, "admin", "Office Admin", "ADMIN");
        MainFrame frame = Main.buildMainFrame(user);
        frame.setLoggedInUser(user);
        frame.setSize(1100, 715);

        String[] pages = {"dashboard", "properties", "owners", "renters", "rent",
                "sales", "payments", "repairs", "reports", "settings"};
        int problems = 0;
        for (String page : pages) {
            SwingUtilities.invokeAndWait(() -> {
                frame.setVisible(true);
                frame.navigate(page);
                frame.validate();
            });
            Thread.sleep(400);
            List<String> issues = new ArrayList<>();
            Component contentPane = frame.getContentPane();
            SwingUtilities.invokeAndWait(() -> walk(contentPane, contentPane, issues));
            if (issues.isEmpty()) {
                System.out.println("[ok]   " + page);
            } else {
                problems += issues.size();
                System.out.println("[FAIL] " + page);
                issues.forEach(s -> System.out.println("       - " + s));
            }
        }

        SwingUtilities.invokeAndWait(frame::dispose);
        System.out.println(problems == 0 ? "LAYOUT AUDIT PASSED"
                : "LAYOUT AUDIT FOUND " + problems + " PROBLEM(S)");
        System.exit(problems == 0 ? 0 : 1);
    }

    private static void walk(Component c, Component root, List<String> issues) {
        if (!c.isVisible()) {
            return;
        }
        String id = describe(c);
        Dimension size = c.getSize();

        // spacers (Box.Filler), glue and empty filter panels are meant to be
        // tiny - only components that actually carry content are checked
        boolean hasContent = (c instanceof Container container && container.getComponentCount() > 0)
                || (c instanceof JLabel label && !label.getText().isBlank());
        if (hasContent && (size.width <= 1 || size.height <= 1)) {
            issues.add("zero size: " + id + " " + size);
        }

        if (c instanceof JLabel label && !label.getText().isBlank()) {
            if (label.getText().startsWith("<html>")) {
                // wrapped HTML: check the fixed wrap width instead of the
                // preferred size (which HTML labels report oddly)
                int wrap = htmlWrapWidth(label.getText());
                if (wrap > 0 && wrap > size.width) {
                    issues.add("html wrap wider than box (" + wrap + ">" + size.width + "): " + id);
                }
            } else {
                Dimension preferred = label.getPreferredSize();
                if (preferred.width > size.width + 2) {
                    issues.add("text clipped (" + preferred.width + ">" + size.width + "): " + id
                            + " '" + label.getText() + "'");
                }
            }
        }

        // negative positions mean components are drawn on top of each other
        if (c.getX() < -2 || c.getY() < -2) {
            issues.add("negative position: " + id + " at " + c.getLocation());
        }

        // content that sticks out of the window is drawn outside the frame -
        // a card whose height was measured before its children wrapped, for
        // example. Scrolled content (inside a JViewport) is allowed to be
        // larger than the window, everything else is not.
        if (!insideViewport(c, root)) {
            Rectangle onScreen = SwingUtilities.convertRectangle(
                    c, new Rectangle(0, 0, c.getWidth(), c.getHeight()), root);
            if (onScreen.y + onScreen.height > root.getHeight() + 2) {
                issues.add("overflows below the window (" + (onScreen.y + onScreen.height)
                        + ">" + root.getHeight() + "): " + id);
            } else if (onScreen.x + onScreen.width > root.getWidth() + 2) {
                issues.add("overflows to the right (" + (onScreen.x + onScreen.width)
                        + ">" + root.getWidth() + "): " + id);
            }
        }

        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                walk(child, root, issues);
            }
        }
    }

    /** True when the component lives inside a scroll pane (expected to overflow). */
    private static boolean insideViewport(Component c, Component root) {
        for (Component parent = c.getParent(); parent != null && parent != root;
             parent = parent.getParent()) {
            if (parent instanceof JViewport) {
                return true;
            }
        }
        return false;
    }

    private static int htmlWrapWidth(String html) {
        Matcher matcher = HTML_WRAP.matcher(html);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }

    private static String describe(Component c) {
        StringBuilder sb = new StringBuilder(c.getClass().getSimpleName());
        if (c instanceof JLabel label && !label.getText().isBlank()) {
            String text = label.getText().replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
            sb.append("['").append(text).append("']");
        }
        sb.append(" at ").append(c.getLocation());
        return sb.toString();
    }
}
