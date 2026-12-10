package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * The one button style used across the application.
 * Rounded rectangle, flat colour, darker colour on hover.
 */
public class StyledButton extends JButton {

    public enum Type {PRIMARY, SECONDARY, DANGER, GHOST}

    private final Type type;
    private final int arc;
    private boolean hovering;

    public StyledButton(String text, Type type) {
        this(text, type, 13, true);
    }

    public StyledButton(String text, Type type, int fontSize, boolean filled) {
        super(text);
        this.type = type;
        this.arc = 6;
        setFont(UITheme.bold(fontSize));
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        setMargin(new java.awt.Insets(8, 14, 8, 14));
        setPreferredSize(new Dimension(Math.max(90, getPreferredSize().width), 34));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    public static StyledButton primary(String text) {
        return new StyledButton(text, Type.PRIMARY);
    }

    public static StyledButton secondary(String text) {
        return new StyledButton(text, Type.SECONDARY);
    }

    public static StyledButton danger(String text) {
        return new StyledButton(text, Type.DANGER);
    }

    public static StyledButton ghost(String text) {
        return new StyledButton(text, Type.GHOST);
    }

    private Color backgroundColour() {
        boolean enabled = isEnabled();
        switch (type) {
            case PRIMARY:
                if (!enabled) return new Color(0x93, 0xC5, 0xFD);
                return hovering ? UITheme.PRIMARY_HOVER : UITheme.PRIMARY;
            case DANGER:
                if (!enabled) return new Color(0xFC, 0xA5, 0xA5);
                return hovering ? new Color(0xB9, 0x1C, 0x1C) : UITheme.ERROR;
            case SECONDARY:
                if (!enabled) return new Color(0xF3, 0xF4, 0xF6);
                return hovering ? new Color(0xEB, 0xED, 0xF0) : UITheme.CARD;
            case GHOST:
            default:
                if (!enabled) return UITheme.APP_BACKGROUND;
                return hovering ? UITheme.NEUTRAL_SOFT : UITheme.APP_BACKGROUND;
        }
    }

    private Color textColour() {
        if (!isEnabled()) {
            return UITheme.TEXT_SECONDARY;
        }
        switch (type) {
            case PRIMARY:
            case DANGER:
                return Color.WHITE;
            default:
                return UITheme.TEXT;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        g2.setColor(backgroundColour());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);

        if (type == Type.SECONDARY && isEnabled()) {
            g2.setColor(hovering ? UITheme.TEXT_SECONDARY : UITheme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }

        g2.setColor(textColour());
        g2.setFont(getFont());
        Font f = getFont();
        int x = (getWidth() - g2.getFontMetrics(f).stringWidth(getText())) / 2;
        int y = (getHeight() + g2.getFontMetrics(f).getAscent() - g2.getFontMetrics(f).getDescent()) / 2;
        g2.drawString(getText(), x, y);
        g2.dispose();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        repaint();
    }
}
