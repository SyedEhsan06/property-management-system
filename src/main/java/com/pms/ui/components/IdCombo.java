package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * A dropdown that shows a friendly label but remembers the record id behind it.
 * Every "pick a property / owner / renter" row in a form uses this, so the
 * database id never leaks into the screen.
 */
public class IdCombo extends JComboBox<String> {

    private final List<Integer> ids = new ArrayList<>();

    public IdCombo() {
        setFont(UITheme.regular(UITheme.SIZE_BASE));
        setPreferredSize(new Dimension(10, 36));
        setFocusable(false);
    }

    /** Replaces the choices. `labels` and `ids` must be the same size. */
    public void setChoices(List<Integer> ids, List<String> labels) {
        this.ids.clear();
        if (ids != null) {
            this.ids.addAll(ids);
        }
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        if (labels != null) {
            for (String label : labels) {
                model.addElement(label);
            }
        }
        setModel(model);
        setSelectedIndex(model.getSize() > 0 ? 0 : -1);
    }

    /** Adds a non-selectable hint row at the top (used for "optional" picks). */
    public void addPlaceholder(String text) {
        DefaultComboBoxModel<String> model = (DefaultComboBoxModel<String>) getModel();
        model.insertElementAt(text, 0);
        ids.add(0, -1);
        setSelectedIndex(0);
    }

    /** Id of the selected row, or -1 when nothing (or the placeholder) is picked. */
    public int selectedId() {
        int index = getSelectedIndex();
        if (index < 0 || index >= ids.size()) {
            return -1;
        }
        return ids.get(index);
    }

    /** Selects the row that belongs to the given id (keeps the first row when unknown). */
    public void selectId(Integer id) {
        if (id == null) {
            return;
        }
        int index = ids.indexOf(id);
        setSelectedIndex(index >= 0 ? index : Math.max(0, Math.min(getSelectedIndex(), ids.size() - 1)));
    }

    public boolean hasSelection() {
        return selectedId() > 0 || (selectedId() == -1 && getSelectedIndex() >= 0 && ids.isEmpty());
    }
}
