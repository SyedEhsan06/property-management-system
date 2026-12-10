package com.pms.ui.dialogs;

import com.pms.service.ServiceException;
import com.pms.ui.components.StyledButton;
import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * Base class for every form dialog (Add / Edit).
 *
 * Gives each dialog the same header, two column form grid, inline error strip
 * and Cancel / Save footer. Subclasses only collect the fields and write the
 * record inside {@link #onSave()}.
 */
public abstract class BaseDialog extends JDialog {

    private final JPanel body = new JPanel(new GridBagLayout());
    private final GridBagConstraints constraints = new GridBagConstraints();
    private final JPanel errorBox = new JPanel(new BorderLayout());
    private final JLabel errorText = new JLabel(" ");
    private final StyledButton saveButton = StyledButton.primary("Save");
    private final JLabel heading = new JLabel();
    private int row;
    private int bodyWidth = 560;

    protected BaseDialog(Window owner, String title, String subtitle) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        heading.setText(title);
        heading.setFont(UITheme.bold(17));
        heading.setForeground(UITheme.TEXT);

        JLabel sub = new JLabel(subtitle == null ? "" : subtitle);
        sub.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        sub.setForeground(UITheme.TEXT_SECONDARY);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        header.add(heading);
        header.add(Box.createVerticalStrut(3));
        header.add(sub);

        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(6, 22, 6, 22));
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        errorBox.setOpaque(true);
        errorBox.setBackground(UITheme.ERROR_SOFT);
        errorBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.ERROR),
                BorderFactory.createEmptyBorder(9, 22, 9, 22)));
        errorText.setFont(UITheme.bold(UITheme.SIZE_SMALL));
        errorText.setForeground(UITheme.ERROR);
        errorBox.add(errorText, BorderLayout.CENTER);
        errorBox.setVisible(false);

        StyledButton cancelButton = StyledButton.secondary("Cancel");
        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> handleSave());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        footer.add(buttons, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.CARD);
        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(errorBox, BorderLayout.NORTH);
        south.add(footer, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(saveButton);
        applyConstraintsDefaults();
    }

    private void applyConstraintsDefaults() {
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.insets = new Insets(6, 0, 6, 16);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.LINE_START;
    }

    // ------------------------------------------------------------- form rows

    /** Label on the left, field on the right (two column row). */
    protected void addRow(String label, JComponent field, boolean required) {
        JLabel l = com.pms.ui.components.Fields.label(label, required);
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 0;
        constraints.gridwidth = 1;
        constraints.insets = new Insets(6, 0, 6, 16);
        body.add(l, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.insets = new Insets(6, 0, 6, 0);
        body.add(field, constraints);
        row++;
    }

    /** Label above the field, field spans the whole row. */
    protected void addWideRow(String label, JComponent field, boolean required) {
        JLabel l = com.pms.ui.components.Fields.label(label, required);
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(6, 0, 2, 0);
        body.add(l, constraints);

        constraints.gridy = row + 1;
        constraints.insets = new Insets(0, 0, 6, 0);
        body.add(field, constraints);
        row += 2;
        constraints.gridwidth = 1;
    }

    /** Full width element without a label (check boxes, notes, hints). */
    protected void addFullRow(JComponent component) {
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(8, 0, 6, 0);
        body.add(component, constraints);
        row++;
        constraints.gridwidth = 1;
    }

    // ----------------------------------------------------------- error strip

    protected void showError(String message) {
        errorText.setText(message == null || message.isBlank() ? "Please check the entered information." : message);
        errorBox.setVisible(true);
        revalidate();
        repaint();
    }

    protected void clearError() {
        errorText.setText(" ");
        errorBox.setVisible(false);
    }

    protected void setSaveText(String text) {
        saveButton.setText(text);
    }

    protected void setBodyWidth(int width) {
        this.bodyWidth = width;
    }

    protected void setTitleText(String text) {
        heading.setText(text);
    }

    // ----------------------------------------------------------------- save

    private void handleSave() {
        clearError();
        try {
            if (onSave()) {
                dispose();
            }
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            System.err.println("Dialog save failed: " + e.getMessage());
            showError("Unable to save. Please check the entered information.");
        }
    }

    /** @return true when the record was saved and the dialog can close. */
    protected abstract boolean onSave() throws Exception;

    /** Packs, sizes and centres the dialog over its parent. */
    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            pack();
            int width = Math.max(getPreferredSize().width, Math.min(bodyWidth + 60, 720));
            // long forms (like the property form) scroll instead of running
            // off the bottom of the screen
            int maxHeight = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds().height - 60;
            int height = Math.min(getPreferredSize().height, Math.max(420, maxHeight));
            setSize(width, height);
            setLocationRelativeTo(getOwner());
        }
        super.setVisible(visible);
    }

    /** Convenience for dialogs created from a frame. */
    protected static Frame ownerFrame(Window window) {
        return window instanceof Frame f ? f : null;
    }
}
