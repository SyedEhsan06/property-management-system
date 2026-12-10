package com.pms.ui.dialogs;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Small helpers so every message box looks and behaves the same.
 * Messages are always plain, friendly sentences - never SQL text.
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    /** Yes/No confirmation used before every delete. */
    public static boolean confirm(Component parent, String title, String message) {
        int result = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }

    /** Shows an exception without leaking the stack trace to the user. */
    public static void failed(Component parent, String message, Exception e) {
        System.err.println(message + " -> " + e.getMessage());
        e.printStackTrace();
        error(parent, "Something went wrong", message);
    }
}
