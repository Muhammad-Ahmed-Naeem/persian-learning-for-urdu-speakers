package com.persianlearning.presentation.view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central design-system for the Persian Learning App.
 * Import this class in every view and call AppTheme.apply() in Main.
 */
public class AppTheme {

    // ── Palette ─────────────────────────────────────────────────────────────
    public static final Color BG_PAGE       = new Color(0xF7F5EE);
    public static final Color BG_PANEL      = new Color(0xFFFDF7);
    public static final Color BG_INPUT      = new Color(0xFFFDF7);
    public static final Color BG_LIST       = new Color(0xFFFDF7);
    public static final Color BG_TABLE_ALT  = new Color(0xF1F2E9);

    public static final Color ACCENT        = new Color(0x173C37);
    public static final Color ACCENT_HOVER  = new Color(0x24534A);
    public static final Color ACCENT_LIGHT  = new Color(0xE4EBDF);
    /** Light inner focus ring against dark buttons. */
    public static final Color FOCUS_HAZE    = new Color(0xF3D9AB);

    public static final Color TEXT_PRIMARY   = new Color(0x203E38);
    public static final Color TEXT_SECONDARY = new Color(0x526B61);
    public static final Color TEXT_DISABLED  = new Color(0x68726C);
    public static final Color TEXT_ON_ACCENT = Color.WHITE;

    public static final Color BORDER_LIGHT  = new Color(0xCBCFC2);
    public static final Color BORDER_FOCUS  = new Color(0x94452D);
    public static final Color SELECTION_BG  = new Color(0xE4EBDF);
    public static final Color SELECTION_FG  = new Color(0x203E38);

    public static final Color SUCCESS       = new Color(0x3B7A57);
    public static final Color WARNING       = new Color(0x8B5E00);

    // ── Typography ───────────────────────────────────────────────────────────
    private static final Logger LOGGER = Logger.getLogger(AppTheme.class.getName());
    private static final String SCRIPT_SAMPLE = "ٹڈڑگےژپچک";
    private static final Font UI_FONT = installedFont("Segoe UI", "Dialog", 14);

    public static final Font FONT_TITLE    = UI_FONT.deriveFont(Font.BOLD, 22f);
    public static final Font FONT_SUBTITLE = UI_FONT.deriveFont(Font.BOLD, 16f);
    public static final Font FONT_BODY     = UI_FONT;
    public static final Font FONT_SMALL    = UI_FONT.deriveFont(13f);
    public static final Font FONT_BUTTON   = UI_FONT.deriveFont(Font.BOLD, 14f);
    public static final Font FONT_RTL      = installedFont("Dubai", "Tahoma", 17);
    public static final Font FONT_URDU_HEADING = loadUrduHeading();
    public static final Font FONT_URDU_READING = FONT_URDU_HEADING.deriveFont(22f);

    private static Font installedFont(String family, String fallback, int size) {
        Font preferred = new Font(family, Font.PLAIN, size);
        if (family.equalsIgnoreCase(preferred.getFamily())) {
            if (!family.equals("Dubai") || preferred.canDisplayUpTo(SCRIPT_SAMPLE) < 0) {
                return preferred;
            }
        }
        return new Font(fallback, Font.PLAIN, size);
    }

    private static Font loadUrduHeading() {
        try (InputStream stream = AppTheme.class.getResourceAsStream("/fonts/NotoNastaliqUrdu.ttf")) {
            if (stream != null) {
                return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(28f);
            }
            LOGGER.warning("Bundled Urdu heading font is missing; using the RTL font.");
        } catch (IOException | FontFormatException ex) {
            LOGGER.log(Level.WARNING, "Could not load the bundled Urdu heading font.", ex);
        }
        return FONT_RTL.deriveFont(28f);
    }

    private static boolean usesArabicScript(String text) {
        return text != null && text.codePoints().anyMatch(
                point -> Character.UnicodeScript.of(point) == Character.UnicodeScript.ARABIC);
    }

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
        btn.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_BUTTON);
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
        btn.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_BUTTON);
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
        btn.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_BUTTON);
        btn.setForeground(BORDER_FOCUS);
        btn.setBackground(BG_PAGE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_FOCUS, 1),
            BorderFactory.createEmptyBorder(7, 17, 7, 17)
        ));
        return btn;
    }

    private enum ButtonKind { PRIMARY, SECONDARY, DANGER }

    /** Keep the keyboard focus visible on both light and dark controls. */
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
                    // The inner focus ring is painted after the button content.
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (isFocusOwner()) {
                Graphics2D overlay = (Graphics2D) g.create();
                overlay.setColor(TEXT_ON_ACCENT.equals(getForeground()) ? FOCUS_HAZE : BORDER_FOCUS);
                overlay.setStroke(new BasicStroke(2f));
                overlay.drawRect(3, 3, getWidth() - 7, getHeight() - 7);
                overlay.dispose();
            }
        }
    }

    static void styleWorkspaceTabs(JTabbedPane tabs) {
        tabs.setFont(FONT_BUTTON.deriveFont(15f));
        tabs.setBackground(BG_PAGE);
        tabs.setForeground(TEXT_PRIMARY);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(8, 12, 8, 12);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
            }

            @Override protected int calculateTabHeight(int placement, int index, int fontHeight) {
                return Math.max(40, super.calculateTabHeight(placement, index, fontHeight));
            }

            @Override protected void paintTabBackground(Graphics g, int placement, int index,
                    int x, int y, int width, int height, boolean selected) {
                Graphics2D surface = (Graphics2D) g.create();
                surface.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = index == getRolloverTab() && tabPane.isEnabledAt(index);
                surface.setColor(selected ? ACCENT_LIGHT : hover ? BG_TABLE_ALT : BG_PAGE);
                surface.fillRoundRect(x + 1, y + 2, width - 2, height - 3, 10, 10);
                surface.dispose();
            }

            @Override protected void paintTabBorder(Graphics g, int placement, int index,
                    int x, int y, int width, int height, boolean selected) {
                if (selected) {
                    g.setColor(ACCENT);
                    g.fillRoundRect(x + 8, y + height - 4, width - 16, 3, 3, 3);
                }
            }
        });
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

    private static JLabel scriptLabel(String text) {
        JLabel label = new JLabel(text);
        if (usesArabicScript(text)) {
            label.setComponentOrientation(java.awt.ComponentOrientation.RIGHT_TO_LEFT);
            label.setBorder(BorderFactory.createEmptyBorder(3, 6, 4, 6));
        }
        return label;
    }

    static JPanel adminHeader(JLabel title, JLabel subtitle, JButton back) {
        title.setHorizontalAlignment(SwingConstants.LEFT);
        title.setFont(FONT_RTL.deriveFont(Font.BOLD, 19f));
        title.setForeground(ACCENT);
        title.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));

        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);
        // Reserve the same two-line height even on screens with just a title.
        JLabel caption = subtitle == null ? new JLabel(" ") : subtitle;
        caption.setFont(FONT_RTL.deriveFont(14f));
        caption.setHorizontalAlignment(SwingConstants.LEFT);
        labels.add(title, BorderLayout.CENTER);
        if (subtitle != null) labels.add(caption, BorderLayout.SOUTH);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(ACCENT_LIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        if (back != null) {
            JPanel navigation = new JPanel(new GridBagLayout());
            navigation.setOpaque(false);
            navigation.add(back);
            header.add(navigation, BorderLayout.WEST);
        }
        header.add(labels, BorderLayout.CENTER);
        if (subtitle == null) {
            Dimension size = labels.getPreferredSize();
            labels.setPreferredSize(new Dimension(size.width, size.height + caption.getPreferredSize().height));
        }
        return header;
    }

    /** A styled label for form field captions. */
    public static JLabel captionLabel(String text) {
        JLabel lbl = scriptLabel(text);
        lbl.setFont(usesArabicScript(text) ? FONT_RTL : FONT_SMALL);
        lbl.setForeground(TEXT_SECONDARY);
        return lbl;
    }

    /** A styled section heading label. */
    public static JLabel headingLabel(String text) {
        JLabel lbl = scriptLabel(text);
        lbl.setFont(usesArabicScript(text) ? FONT_URDU_HEADING : FONT_TITLE);
        lbl.setForeground(TEXT_PRIMARY);
        return lbl;
    }

    /** A styled sub-heading label. */
    public static JLabel subheadingLabel(String text) {
        JLabel lbl = scriptLabel(text);
        lbl.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_SUBTITLE);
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
     * Call once in Main BEFORE any views are created.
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