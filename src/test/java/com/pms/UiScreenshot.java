package com.pms;

import com.pms.model.User;
import com.pms.ui.LoginFrame;
import com.pms.ui.MainFrame;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.OwnerDialog;
import com.pms.ui.dialogs.PaymentDialog;
import com.pms.ui.dialogs.PropertyDialog;
import com.pms.ui.dialogs.RepairDialog;
import com.pms.ui.dialogs.RentDialog;
import com.pms.ui.dialogs.RenterDialog;
import com.pms.ui.dialogs.SaleDialog;
import com.pms.util.UITheme;

import javax.imageio.ImageIO;
import java.awt.Dialog;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Development helper: shows each window briefly and paints it into a PNG so
 * the interface can be inspected (and the college screenshots produced)
 * without clicking through the app by hand.
 *
 * Run with:
 *   mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=cp.txt
 *   java -cp target/classes:target/test-classes:$(cat cp.txt) com.pms.UiScreenshot
 */
public final class UiScreenshot {

    private UiScreenshot() {
    }

    public static void main(String[] args) throws Exception {
        UITheme.applyDefaults();
        File outDir = new File(args.length > 0 ? args[0] : "screenshots");
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IllegalStateException("Cannot create folder " + outDir);
        }

        if (args.length > 0 && "dialogs".equals(args[0])) {
            File dir = new File(args.length > 1 ? args[1] : "screenshots/dialogs");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Cannot create folder " + dir);
            }
            captureDialogs(dir);
            return;
        }

        LoginFrame login = new LoginFrame();
        login.bindActions();
        capture(login, new File(outDir, "01-login.png"));
        login.dispose();

        User user = new User(1, "admin", "Office Admin", "ADMIN");
        MainFrame frame = Main.buildMainFrame(user);
        frame.setLoggedInUser(user);

        String[] pages = args.length > 1
                ? java.util.Arrays.copyOfRange(args, 1, args.length)
                : new String[]{"dashboard", "properties", "owners", "renters", "rent",
                "sales", "payments", "repairs", "reports", "settings"};
        int index = 2;
        for (String page : pages) {
            frame.navigate(page);
            capture(frame, new File(outDir, String.format("%02d-%s.png", index++, page)));
            if ("dashboard".equals(page)) {
                System.out.println("FRAME " + frame.getSize() + " max="
                        + java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
                System.out.println("DEBUG " + Main.dashboardPanel().debugKpis());
            }
        }
        frame.dispose();
        System.out.println("Screenshots written to " + outDir.getAbsolutePath());
        System.exit(0);
    }

    /**
     * A Swing window only renders when it is showing, so the window is made
     * visible for a moment, painted into a buffer, then hidden again.
     */    private static void capture(JFrame frame, File file) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (!frame.isVisible()) {
                frame.setVisible(true);
            }
        });
        Thread.sleep(500);
        SwingUtilities.invokeAndWait(() -> {
            int w = Math.max(frame.getRootPane().getWidth(), 400);
            int h = Math.max(frame.getRootPane().getHeight(), 300);
            BufferedImage image = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.scale(2, 2);
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, w, h);
            frame.getRootPane().paintAll(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", file);
                System.out.println("wrote " + file.getPath() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            if (!"01-login.png".equals(file.getName())) {
                frame.setVisible(false);
            }
        });
    }

    /** Opens every form dialog non-modally and paints it into a PNG. */
    private static void captureDialogs(File dir) throws Exception {
        String actor = "Office Admin";
        MainFrame frame = Main.buildMainFrame(new User(1, "admin", actor, "ADMIN"));

        captureDialog(dir, "01-property-add", new PropertyDialog(frame, null, actor, null));
        captureDialog(dir, "02-owner-add", new OwnerDialog(frame, null, actor, null));
        captureDialog(dir, "03-renter-add", new RenterDialog(frame, null, actor, null));
        captureDialog(dir, "04-rent-add", new RentDialog(frame, null, actor, null));
        captureDialog(dir, "05-payment-add", new PaymentDialog(frame, null, actor, null));
        captureDialog(dir, "06-sale-add", new SaleDialog(frame, null, actor, null));
        captureDialog(dir, "07-repair-add", new RepairDialog(frame, null, actor, null));
        captureDialog(dir, "08-property-view", new DetailsDialog(frame, "Ganga Residency 2BHK",
                "P-1001 - Apartment",
                new String[][]{
                        DetailsDialog.row("Status", "Available"),
                        DetailsDialog.row("Owner", "Ramesh Prasad"),
                        DetailsDialog.row("City", "Patna"),
                        DetailsDialog.row("Monthly rent", "₹18,000")
                }));

        frame.dispose();
        System.out.println("Dialog screenshots written to " + dir.getAbsolutePath());
        System.exit(0);
    }

    /** Shows a dialog for a moment, paints its root pane, then closes it. */
    private static void captureDialog(File dir, String name, JDialog dialog) throws Exception {
        dialog.setModalityType(Dialog.ModalityType.MODELESS);
        SwingUtilities.invokeAndWait(() -> dialog.setVisible(true));
        Thread.sleep(700);
        SwingUtilities.invokeAndWait(() -> {
            int w = Math.max(dialog.getRootPane().getWidth(), 400);
            int h = Math.max(dialog.getRootPane().getHeight(), 300);
            BufferedImage image = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.scale(2, 2);
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, w, h);
            dialog.getRootPane().paintAll(g);
            g.dispose();
            File file = new File(dir, name + ".png");
            try {
                ImageIO.write(image, "png", file);
                System.out.println("wrote " + file.getPath() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            dialog.dispose();
        });
    }

    /** Paints a detached component (used for individual widgets). */
    public static void snap(Component c, File file) throws Exception {
        c.setSize(c.getPreferredSize());
        c.validate();
        int w = Math.max(c.getWidth(), 100);
        int h = Math.max(c.getHeight(), 100);
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = image.createGraphics();
        g.setColor(c.getBackground() == null ? java.awt.Color.WHITE : c.getBackground());
        g.fillRect(0, 0, w, h);
        c.paintAll(g);
        g.dispose();
        ImageIO.write(image, "png", file);
        System.out.println("wrote " + file.getPath() + " (" + image.getWidth() + "x" + image.getHeight() + ")");
    }
}
