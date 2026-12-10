package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Color;
import java.awt.Font;
import java.util.function.Consumer;

/**
 * Rounded search box with a small "Search..." hint.
 * Fires a callback after every keystroke so tables can filter live.
 */
public class SearchField extends JTextField {

    private final String placeholder;
    private boolean showingPlaceholder;
    private Consumer<String> onSearch;

    public SearchField(String placeholder, int columns) {
        super(columns);
        this.placeholder = placeholder;
        setFont(UITheme.regular(UITheme.SIZE_BASE));
        setForeground(UITheme.TEXT);
        setCaretColor(UITheme.TEXT);
        setBorder(BorderFactory.createCompoundBorder(
                RoundedBorder.create(UITheme.BORDER, 8),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));
        showPlaceholder();

        getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                fire();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                fire();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                fire();
            }
        });

        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (showingPlaceholder) {
                    setText("");
                    showingPlaceholder = false;
                    setForeground(UITheme.TEXT);
                }
                setBorder(BorderFactory.createCompoundBorder(
                        RoundedBorder.create(UITheme.PRIMARY, 8),
                        BorderFactory.createEmptyBorder(7, 12, 7, 12)));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (getText().isEmpty()) {
                    showPlaceholder();
                }
                setBorder(BorderFactory.createCompoundBorder(
                        RoundedBorder.create(UITheme.BORDER, 8),
                        BorderFactory.createEmptyBorder(7, 12, 7, 12)));
            }
        });
    }

    private void showPlaceholder() {
        showingPlaceholder = true;
        setText(placeholder);
        setForeground(new Color(0x9C, 0xA3, 0xAF));
    }

    private void fire() {
        if (showingPlaceholder) {
            return;
        }
        if (onSearch != null) {
            onSearch.accept(getText());
        }
    }

    /** Real query text - the placeholder itself is never sent to the DAO. */
    public String getQuery() {
        if (showingPlaceholder || getText().equals(placeholder)) {
            return "";
        }
        return getText().trim();
    }

    public void setOnSearch(Consumer<String> onSearch) {
        this.onSearch = onSearch;
    }

    public void clear() {
        setText("");
        if (hasFocus()) {
            showingPlaceholder = false;
            setForeground(UITheme.TEXT);
        } else {
            showPlaceholder();
        }
    }

    public void setQuery(String text) {
        showingPlaceholder = false;
        setForeground(UITheme.TEXT);
        setText(text);
    }
}
