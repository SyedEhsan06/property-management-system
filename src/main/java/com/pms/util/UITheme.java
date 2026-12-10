package com.pms.util;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;

/**
 * Colour and typography tokens for the whole application.
 * Light, calm, business-like - one place to keep the look consistent.
 */
public final class UITheme {

    private UITheme() {
    }

    // ----- palette -----
    public static final Color APP_BACKGROUND = new Color(0xF6, 0xF7, 0xF9);
    public static final Color CARD = Color.WHITE;
    public static final Color SIDEBAR = new Color(0x11, 0x18, 0x27);
    public static final Color SIDEBAR_HOVER = new Color(0x1F, 0x29, 0x37);
    public static final Color SIDEBAR_ACTIVE = new Color(0x25, 0x63, 0xEB);
    public static final Color SIDEBAR_TEXT = new Color(0x9C, 0xA3, 0xAF);
    public static final Color SIDEBAR_TEXT_ACTIVE = Color.WHITE;

    public static final Color PRIMARY = new Color(0x25, 0x63, 0xEB);
    public static final Color PRIMARY_HOVER = new Color(0x1D, 0x4E, 0xD8);
    public static final Color PRIMARY_SOFT = new Color(0xEF, 0xF6, 0xFF);

    public static final Color TEXT = new Color(0x11, 0x18, 0x27);
    public static final Color TEXT_SECONDARY = new Color(0x6B, 0x72, 0x80);
    public static final Color BORDER = new Color(0xE5, 0xE7, 0xEB);

    public static final Color SUCCESS = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_SOFT = new Color(0xEC, 0xFD, 0xF5);
    public static final Color WARNING = new Color(0xEA, 0x8A, 0x00);
    public static final Color WARNING_SOFT = new Color(0xFF, 0xF7, 0xED);
    public static final Color ERROR = new Color(0xDC, 0x26, 0x26);
    public static final Color ERROR_SOFT = new Color(0xFE, 0xF2, 0xF2);
    public static final Color INFO = new Color(0x25, 0x63, 0xEB);
    public static final Color INFO_SOFT = new Color(0xEF, 0xF6, 0xFF);
    public static final Color NEUTRAL_SOFT = new Color(0xF3, 0xF4, 0xF6);

    public static final Color TABLE_HEADER_BG = new Color(0xF9, 0xFA, 0xFB);
    public static final Color TABLE_ROW_ALT = new Color(0xFA, 0xFB, 0xFC);
    public static final Color TABLE_SELECTION = new Color(0xDB, 0xEA, 0xFE);
    public static final Color HOVER_ROW = new Color(0xF3, 0xF4, 0xF6);

    // ----- typography -----
    private static final String FAMILY = resolveFamily();

    public static final int SIZE_BASE = 13;
    public static final int SIZE_SMALL = 12;
    public static final int SIZE_TINY = 11;
    public static final int SIZE_TITLE = 20;
    public static final int SIZE_SECTION = 15;
    public static final int SIZE_KPI = 24;

    private static String resolveFamily() {
        // Airlask/Helvetica on macOS, Segoe UI on Windows, sans-serif elsewhere.
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Segoe UI";
        }
        if (os.contains("mac")) {
            return "Helvetica Neue";
        }
        return "SansSerif";
    }

    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    public static Font regular(int size) {
        return font(Font.PLAIN, size);
    }

    public static Font bold(int size) {
        return font(Font.BOLD, size);
    }

    // ----- borders -----
    public static Border lineBorder() {
        return BorderFactory.createLineBorder(BORDER);
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16));
    }

    public static Border cardBorder(int padding) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }

    /**
     * Applies global look-and-feel defaults so plain Swing widgets
     * (dialogs, combo boxes, spinners, tables) match the theme.
     */
    public static void applyDefaults() {
        UIManager.put("Label.font", bold(SIZE_BASE));
        UIManager.put("Label.foreground", TEXT);

        UIManager.put("Button.font", bold(SIZE_BASE));
        UIManager.put("Panel.background", APP_BACKGROUND);
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("OptionPane.messageFont", regular(SIZE_BASE));
        UIManager.put("OptionPane.buttonFont", bold(SIZE_BASE));

        UIManager.put("TextField.font", regular(SIZE_BASE));
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextField.border", fieldBorder());
        UIManager.put("PasswordField.font", regular(SIZE_BASE));
        UIManager.put("PasswordField.border", fieldBorder());

        UIManager.put("TextArea.font", regular(SIZE_BASE));
        UIManager.put("TextPane.font", regular(SIZE_BASE));
        UIManager.put("EditorPane.font", regular(SIZE_BASE));

        UIManager.put("ComboBox.font", regular(SIZE_BASE));
        UIManager.put("ComboBox.background", CARD);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        UIManager.put("Spinner.font", regular(SIZE_BASE));
        UIManager.put("Spinner.border", fieldBorder());

        UIManager.put("Table.font", regular(SIZE_BASE));
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.selectionBackground", TABLE_SELECTION);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.font", bold(SIZE_SMALL));
        UIManager.put("TableHeader.foreground", TEXT_SECONDARY);
        UIManager.put("TableHeader.background", TABLE_HEADER_BG);

        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("Viewport.background", CARD);

        UIManager.put("CheckBox.font", regular(SIZE_BASE));
        UIManager.put("RadioButton.font", regular(SIZE_BASE));
        UIManager.put("ToolTip.font", regular(SIZE_SMALL));

        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumb", new Color(0xD1, 0xD5, 0xDB));
        UIManager.put("ScrollBar.thumbDarkShadow", new Color(0xD1, 0xD5, 0xDB));
        UIManager.put("ScrollBar.thumbHighlight", new Color(0xD1, 0xD5, 0xDB));
        UIManager.put("ScrollBar.thumbShadow", new Color(0xD1, 0xD5, 0xDB));
        UIManager.put("ScrollBar.track", CARD);
        UIManager.put("ScrollBar.arrows", Boolean.FALSE);
    }

    public static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
    }
}
