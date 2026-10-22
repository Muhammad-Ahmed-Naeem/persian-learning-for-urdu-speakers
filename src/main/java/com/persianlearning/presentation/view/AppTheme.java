package com.persianlearning.presentation.view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;

/**
 * Central design-system for the Persian Learning App.
 * Import this class in every view and call AppTheme.apply() in AppMain.
 */
public class AppTheme {

    // ── Palette ─────────────────────────────────────────────────────────────
    public static final Color BG_PAGE       = new Color(0xF5F4F2); // warm off-white
    public static final Color BG_PANEL      = new Color(0xFFFFFF); // pure white cards
    public static final Color BG_INPUT      = new Color(0xF0EEEC); // slightly warm input bg
    public static final Color BG_LIST       = new Color(0xF9F8F7); // list background
    public static final Color BG_TABLE_ALT  = new Color(0xF3F1EF); // zebra-stripe in tables

    public static final Color ACCENT        = new Color(0xA65F48); // lighter maroon-brown primary
    public static final Color ACCENT_HOVER  = new Color(0x945443); // slightly darker on hover
    public static final Color ACCENT_LIGHT  = new Color(0xF3EAE6); // very light tint for header bg
    /** Soft orange overlay when a button has keyboard focus. */
    public static final Color FOCUS_HAZE    = new Color(255, 214, 178, 110);

    public static final Color TEXT_PRIMARY   = new Color(0x1E1512); // near-black warm
    public static final Color TEXT_SECONDARY = new Color(0x5C5048); // muted brown-grey
    public static final Color TEXT_DISABLED  = new Color(0xA89E96);
    public static final Color TEXT_ON_ACCENT = Color.WHITE;

    public static final Color BORDER_LIGHT  = new Color(0xDDD8D3);
    public static final Color BORDER_FOCUS  = new Color(0x7B3F2D);
    public static final Color SELECTION_BG  = new Color(0xFFF0E3); // light orange list/table selection
    public static final Color SELECTION_FG  = new Color(0x1E1512);

    public static final Color SUCCESS       = new Color(0x3B7A57);
    public static final Color WARNING       = new Color(0x8B5E00);

    // ── Typography ───────────────────────────────────────────────────────────
    public static final Font FONT_TITLE    = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY     = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL    = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BUTTON   = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_RTL      = new Font("Tahoma",   Font.PLAIN, 14); // for Persian/Urdu

    // ── Borders ──────────────────────────────────────────────────────────────
    public static Border panelBorder() {
        return BorderFactory.createLineBorder(BORDER_LIGHT, 1);
    }
    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_LIGHT, 1),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
        );
    }
    public static Border cardPadding() {
        return BorderFactory.createEmptyBorder(20, 24, 20, 24);
    }

    // Component builders

    /** Consistent back control for screen headers (top-left). */
    public static JButton backButton() {
        return secondaryButton("Back");
    }

    /** A styled primary (accent-coloured) button. */
    public static JButton primaryButton(String text) {
        ThemedButton btn = new ThemedButton(text, ButtonKind.PRIMARY);
        btn.setFont(FONT_BUTTON);
        btn.setForeground(TEXT_ON_ACCENT);
        btn.setBackground(ACCENT);
        btn.setBorderPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { btn.setBackground(ACCENT_HOVER); }
            public void mouseExited (java.awt.event.MouseEvent e) { btn.setBackground(ACCENT); }
        });
        return btn;
    }

    /** A styled ghost / secondary button. */
    public static JButton secondaryButton(String text) {
        ThemedButton btn = new ThemedButton(text, ButtonKind.SECONDARY);
        btn.setFont(FONT_BUTTON);
        btn.setForeground(ACCENT);
        btn.setBackground(BG_PAGE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT, 1),
            BorderFactory.createEmptyBorder(7, 17, 7, 17)
        ));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { btn.setBackground(ACCENT_LIGHT); }
            public void mouseExited (java.awt.event.MouseEvent e) { btn.setBackground(BG_PAGE); }
        });
        return btn;
    }

    /** A styled danger button (for Delete actions). */
    public static JButton dangerButton(String text) {
        ThemedButton btn = new ThemedButton(text, ButtonKind.DANGER);
        btn.setFont(FONT_BUTTON);
        btn.setForeground(new Color(0xB33000));
        btn.setBackground(BG_PAGE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xB33000), 1),
            BorderFactory.createEmptyBorder(7, 17, 7, 17)
        ));
        return btn;
    }

    private enum ButtonKind { PRIMARY, SECONDARY, DANGER }

    /** Swing button that paints a full-size warm focus haze instead of the native blue ring. */
    private static final class ThemedButton extends JButton {
        ThemedButton(String text, ButtonKind kind) {
            super(text);
            setOpaque(true);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setUI(new BasicButtonUI() {
                @Override
                protected void paintFocus(Graphics g, AbstractButton b, Rectangle viewRect,
                                          Rectangle textRect, Rectangle iconRect) {
                    // Focus is painted in paintComponent so it covers the full button.
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (isFocusOwner()) {
                Graphics2D overlay = (Graphics2D) g.create();
                overlay.setColor(FOCUS_HAZE);
                overlay.fillRect(0, 0, getWidth(), getHeight());
                overlay.dispose();
            }
        }
    }

    /** A styled text field. */
    public static JTextField styledTextField() {
        JTextField field = new JTextField();
        field.setFont(FONT_BODY);
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT);
        field.setBorder(inputBorder());
        return field;
    }

    /** A styled label for form field captions. */
    public static JLabel captionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_SMALL);
        lbl.setForeground(TEXT_SECONDARY);
        return lbl;
    }

    /** A styled section heading label. */
    public static JLabel headingLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_TITLE);
        lbl.setForeground(TEXT_PRIMARY);
        return lbl;
    }

    /** A styled sub-heading label. */
    public static JLabel subheadingLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_SUBTITLE);
        lbl.setForeground(TEXT_SECONDARY);
        return lbl;
    }

    /** Style a JList to match the theme. */
    public static <T> void styleList(JList<T> list) {
        list.setBackground(BG_LIST);
        list.setForeground(TEXT_PRIMARY);
        list.setFont(FONT_BODY);
        list.setFixedCellHeight(36);
        list.setSelectionBackground(SELECTION_BG);
        list.setSelectionForeground(SELECTION_FG);
        list.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> source, Object value, int index,
                                                          boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        source, value, index, selected, focused);
                label.setOpaque(true);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (selected) {
                    label.setBackground(SELECTION_BG);
                    label.setForeground(SELECTION_FG);
                } else {
                    label.setBackground(BG_LIST);
                    label.setForeground(TEXT_PRIMARY);
                }
                return label;
            }
        });
    }

    /** Style a JScrollPane to look clean. */
    public static void styleScrollPane(JScrollPane sp) {
        sp.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        sp.getViewport().setBackground(BG_LIST);
    }

    /** Style a JTable to match the theme. */
    public static void styleTable(javax.swing.JTable table) {
        table.setFont(FONT_RTL);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(BG_PANEL);
        table.setGridColor(BORDER_LIGHT);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(SELECTION_BG);
        table.setSelectionForeground(SELECTION_FG);
        // Style the header
        table.getTableHeader().setFont(FONT_SUBTITLE);
        table.getTableHeader().setBackground(ACCENT_LIGHT);
        table.getTableHeader().setForeground(ACCENT);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT));
    }

    /** Style a JComboBox to match the theme. */
    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setFont(FONT_BODY);
        combo.setBackground(BG_INPUT);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
    }

    /**
     * Call once in AppMain BEFORE any views are created.
     * Sets the system Look-and-Feel and global UI defaults so that all
     * standard Swing controls inherit the theme colours automatically.
     */
    public static void apply() {
        try {
            // Use the system L&F as a base so native widgets (scrollbars etc.) look clean
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }

        // Override key defaults
        UIManager.put("Panel.background",          BG_PAGE);
        UIManager.put("OptionPane.background",      BG_PAGE);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("Button.background",          BG_PAGE);
        UIManager.put("Button.foreground",          TEXT_PRIMARY);
        UIManager.put("Button.focus",               new Color(0,0,0,0));
        UIManager.put("TextField.background",       BG_INPUT);
        UIManager.put("TextField.foreground",       TEXT_PRIMARY);
        UIManager.put("TextArea.background",        BG_INPUT);
        UIManager.put("TextArea.foreground",        TEXT_PRIMARY);
        UIManager.put("List.background",            BG_LIST);
        UIManager.put("List.selectionBackground",   SELECTION_BG);
        UIManager.put("List.selectionForeground",   SELECTION_FG);
        UIManager.put("List.focusCellHighlightColor", SELECTION_BG);
        UIManager.put("List.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        UIManager.put("Table.background",           BG_PANEL);
        UIManager.put("Table.selectionBackground",  SELECTION_BG);
        UIManager.put("Table.selectionForeground",  SELECTION_FG);
        UIManager.put("ComboBox.background",        BG_INPUT);
        UIManager.put("ComboBox.selectionBackground", SELECTION_BG);
        UIManager.put("ScrollPane.background",      BG_PAGE);
        UIManager.put("Viewport.background",        BG_LIST);
        UIManager.put("Label.foreground",           TEXT_PRIMARY);
        UIManager.put("OptionPane.buttonFont",      FONT_BUTTON);
        UIManager.put("OptionPane.messageFont",     FONT_BODY);
    }
}