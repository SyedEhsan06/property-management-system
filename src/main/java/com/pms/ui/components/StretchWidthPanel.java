package com.pms.ui.components;

import javax.swing.JPanel;
import java.awt.Dimension;

/**
 * A panel that always stretches to the width of its scroll pane.
 * Stops dashboards from growing wider than the window (no horizontal scroll bar).
 */
public class StretchWidthPanel extends JPanel implements javax.swing.Scrollable {

    public StretchWidthPanel(java.awt.LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        // Keep the height behaviour of a normal panel, ignore our own width.
        return new Dimension(0, d.height);
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    @Override
    public java.awt.Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
        return 24;
    }

    @Override
    public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
        return 240;
    }
}
