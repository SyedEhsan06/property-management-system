package com.pms.ui;

/**
 * Implemented by module panels that need to reload their data
 * when the user switches to them (or presses Refresh).
 */
public interface Refreshable {

    void onPageShown();
}
