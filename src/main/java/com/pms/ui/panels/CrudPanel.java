package com.pms.ui.panels;

import com.pms.service.ServiceException;
import com.pms.ui.Refreshable;
import com.pms.ui.components.SearchField;
import com.pms.ui.components.StyledButton;
import com.pms.ui.components.TablePane;
import com.pms.ui.components.TableStyler;
import com.pms.ui.dialogs.Dialogs;
import com.pms.util.UITheme;
import com.pms.util.UIUtils;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Shared skeleton for every list module (Properties, Owners, Renters, Rent,
 * Sales, Payments, Repairs):
 *
 *   page header
 *   card -> toolbar   (search, filters, Refresh, Add)
 *           table     (empty state when nothing matches)
 *           footer    (row count, View, Edit, Delete, extra actions)
 *
 * Subclasses only decide how to load rows and what each action does, so all
 * modules look and behave the same and nothing overlaps at 1100 px wide.
 */
public abstract class CrudPanel extends JPanel implements Refreshable {

    protected final String actor;
    protected final JTable table = new JTable();
    protected final TablePane tablePane;
    protected AbstractTableModel model;

    private final SearchField search;
    private final JPanel filterArea = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
    private final JLabel countLabel = new JLabel(" ");
    private final StyledButton refreshButton = StyledButton.ghost("Refresh");
    private final StyledButton viewButton = StyledButton.secondary("View");
    private final StyledButton editButton = StyledButton.secondary("Edit");
    private final StyledButton deleteButton = StyledButton.ghost("Delete");
    private final StyledButton addButton;
    private JPanel footerButtons;
    private final java.util.List<StyledButton> extraActions = new java.util.ArrayList<>();

    private boolean allowView = true;
    private boolean allowEdit = true;
    private boolean allowDelete = true;

    protected CrudPanel(String actor, String title, String subtitle, String searchPlaceholder,
                        String emptyTitle, String emptyMessage, String addLabel) {
        this.actor = actor == null || actor.isBlank() ? "Staff" : actor;
        this.search = new SearchField(searchPlaceholder, 10);
        this.addButton = StyledButton.primary(addLabel);
        this.tablePane = new TablePane(table, emptyTitle, emptyMessage);

        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.APP_BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        add(UIUtils.header(title, subtitle), BorderLayout.NORTH);

        JPanel card = UIUtils.card();
        card.add(buildToolbar(), BorderLayout.NORTH);
        card.add(tablePane, BorderLayout.CENTER);
        card.add(buildFooter(), BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        search.setOnSearch(q -> reload());

        refreshButton.addActionListener(e -> reload());
        viewButton.addActionListener(e -> run(this::viewSelected));
        editButton.addActionListener(e -> run(this::editSelected));
        deleteButton.addActionListener(e -> run(this::deleteSelected));
        addButton.addActionListener(e -> run(this::addSelected));

        table.getSelectionModel().addListSelectionListener(this::selectionChanged);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    run(CrudPanel.this::viewSelected);
                }
            }
        });
        updateActionButtons();
    }

    /** Top row: search box, filters and the Refresh / Add buttons. */
    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new java.awt.GridBagLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.gridy = 0;
        c.fill = java.awt.GridBagConstraints.HORIZONTAL;

        JPanel left = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(search);
        filterArea.setOpaque(false);
        left.add(filterArea);

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(refreshButton);
        right.add(addButton);

        c.gridx = 0;
        c.weightx = 1;
        c.anchor = java.awt.GridBagConstraints.WEST;
        bar.add(left, c);

        c.gridx = 1;
        c.weightx = 0;
        c.fill = java.awt.GridBagConstraints.NONE;
        c.anchor = java.awt.GridBagConstraints.EAST;
        bar.add(right, c);
        return bar;
    }

    /** Bottom row: how many rows, and the actions for the selected row. */
    private JPanel buildFooter() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));

        countLabel.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        countLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        footerButtons = right;
        right.add(viewButton);
        right.add(editButton);
        right.add(deleteButton);

        bar.add(countLabel, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------- toolbars

    /** Adds a filter control (combo box, date field, ...) to the toolbar. */
    protected void addFilter(JComponent filter) {
        filterArea.add(filter);
    }

    /** Convenience for the usual "All / ..." dropdown filters. */
    protected javax.swing.JComboBox<String> addFilterCombo(String[] items, Runnable onChanged) {
        javax.swing.JComboBox<String> combo = new javax.swing.JComboBox<>(items) {
            @Override
            public java.awt.Dimension getPreferredSize() {
                java.awt.Dimension d = super.getPreferredSize();
                return new java.awt.Dimension(Math.max(100, Math.min(106, d.width)), d.height);
            }
        };
        combo.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        combo.setFocusable(false);
        combo.addActionListener(e -> {
            if (onChanged != null && combo.isShowing()) {
                onChanged.run();
            }
        });
        addFilter(combo);
        return combo;
    }

    /** Turns the View / Edit / Delete buttons on or off for this module. */
    protected void setActionVisibility(boolean view, boolean edit, boolean delete) {
        this.allowView = view;
        this.allowEdit = edit;
        this.allowDelete = delete;
        updateActionButtons();
    }

    /**
     * Adds an extra action button to the footer
     * (for example "Change Status" on the Rent page).
     */
    protected void addToolbarAction(StyledButton button, java.awt.event.ActionListener action) {
        if (action != null) {
            button.addActionListener(action);
        }
        extraActions.add(button);
        footerButtons.add(button);
        footerButtons.revalidate();
        footerButtons.repaint();
        updateActionButtons();
    }

    protected void setColumnWidths(int... preferredWidths) {
        for (int i = 0; i < preferredWidths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(preferredWidths[i]);
        }
    }

    protected void bindModel(AbstractTableModel tableModel, String... rightAlignHeaders) {
        this.model = tableModel;
        table.setModel(tableModel);
        TableStyler.apply(table);
        if (rightAlignHeaders.length > 0) {
            TableStyler.rightAlign(table, rightAlignHeaders);
        }
        updateActionButtons();
    }

    // --------------------------------------------------------------- helpers

    protected String query() {
        return search.getQuery();
    }

    protected void setCount(int rows, String noun) {
        String plural = noun.endsWith("y") ? noun.substring(0, noun.length() - 1) + "ies"
                : noun.endsWith("s") || noun.endsWith("x") ? noun + "es" : noun + "s";
        countLabel.setText(rows + " " + (rows == 1 ? noun : plural));
    }

    /** Row in the model for the selected table row, or -1. */
    protected int selectedModelRow() {
        int view = table.getSelectedRow();
        return view < 0 ? -1 : table.convertRowIndexToModel(view);
    }

    protected String filterValue(javax.swing.JComboBox<String> combo) {
        Object value = combo == null ? null : combo.getSelectedItem();
        return value == null ? "" : value.toString();
    }

    protected void showError(String message) {
        Dialogs.error(this, "Not allowed", message);
    }

    protected void info(String title, String message) {
        Dialogs.info(this, title, message);
    }

    protected boolean confirm(String title, String message) {
        return Dialogs.confirm(this, title, message);
    }

    /** Shows a friendly message for an unexpected failure and logs the cause. */
    protected void showFailure(String friendlyMessage, Exception e) {
        Dialogs.failed(this, friendlyMessage, e);
    }

    private void run(Action action) {
        try {
            action.run();
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("That action could not be completed. Please try again.", e);
        }
    }

    private void selectionChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            updateActionButtons();
        }
    }

    private void updateActionButtons() {
        boolean selected = selectedModelRow() >= 0;
        boolean ready = model != null;
        viewButton.setEnabled(selected && allowView && ready);
        editButton.setEnabled(selected && allowEdit && ready);
        deleteButton.setEnabled(selected && allowDelete && ready);
        for (StyledButton extra : extraActions) {
            extra.setEnabled(selected && ready);
        }
        addButton.setEnabled(ready);
        refreshButton.setEnabled(ready);
    }

    // -------------------------------------------------------------- overrides

    /** Reloads the rows from SQLite. Called by Refresh, filters and search. */
    protected abstract void reload();

    protected abstract void viewSelected() throws Exception;

    protected abstract void editSelected() throws Exception;

    protected abstract void deleteSelected() throws Exception;

    protected abstract void addSelected() throws Exception;

    @Override
    public void onPageShown() {
        reload();
    }

    @FunctionalInterface
    protected interface Action {
        void run() throws Exception;
    }
}
