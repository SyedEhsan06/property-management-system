package com.pms.ui.components;

import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/** Simple rounded line border used by the search box and input fields. */
public final class RoundedBorder implements Border {

    private final Color colour;
    private final int arc;
    private final int pad;

    private RoundedBorder(Color colour, int arc, int pad) {
        this.colour = colour;
        this.arc = arc;
        this.pad = pad;
    }

    public static RoundedBorder create(Color colour, int arc) {
        return new RoundedBorder(colour, arc, 1);
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(colour);
        g2.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(0, 0, 0, 0);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}
