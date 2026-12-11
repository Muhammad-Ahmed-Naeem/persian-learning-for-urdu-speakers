package com.persianlearning.presentation.view;

import com.persianlearning.deploy.AppIcon;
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
    public static final Color BG_PAGE       = new Color(0xF3EFE7);
    public static final Color BG_PANEL      = new Color(0xFFFCF5);
    public static final Color BG_INPUT      = new Color(0xFFFCF5);
    public static final Color BG_LIST       = new Color(0xFFFCF5);
    public static final Color BG_TABLE_ALT  = new Color(0xF2EEE5);

    public static final Color ACCENT        = new Color(0x203954);
    public static final Color ACCENT_HOVER  = new Color(0x355674);
    public static final Color ACCENT_LIGHT  = new Color(0xDFE8EE);
    /** Light inner focus ring against dark buttons. */
    public static final Color FOCUS_HAZE    = new Color(0xF3D9AB);

    public static final Color TEXT_PRIMARY   = new Color(0x1C3042);
    public static final Color TEXT_SECONDARY = new Color(0x485768);
    public static final Color TEXT_DISABLED  = new Color(0x465851);
    public static final Color TEXT_ON_ACCENT = Color.WHITE;

    public static final Color BORDER_LIGHT  = new Color(0xD2CBBD);
    public static final Color BORDER_FOCUS  = new Color(0x94452D);
    public static final Color SELECTION_BG  = new Color(0xDFE8EE);
    public static final Color SELECTION_FG  = new Color(0x223B52);

    public static final Color ERROR         = new Color(0xA12632);
    public static final Color ERROR_BG      = new Color(0xFFF0ED);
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
    public static JFrame frame(String title) {
        JFrame frame = new JFrame(title);
        AppIcon.apply(frame);
        return frame;
    }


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
        btn.setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));
        return btn;
    }

    /** A styled ghost / secondary button. */
    public static JButton secondaryButton(String text) {
        ThemedButton btn = new ThemedButton(text, ButtonKind.SECONDARY);
        btn.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_BUTTON);
        btn.setForeground(TEXT_PRIMARY);
        btn.setBackground(BG_PANEL);
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return btn;
    }

    /** A styled danger button (for Delete actions). */
    public static JButton dangerButton(String text) {
        ThemedButton btn = new ThemedButton(text, ButtonKind.DANGER);
        btn.setFont(usesArabicScript(text) ? FONT_RTL.deriveFont(Font.BOLD) : FONT_BUTTON);
        btn.setForeground(BORDER_FOCUS);
        btn.setBackground(BG_PANEL);
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return btn;
    }

    enum Symbol {
        HOME, LIST, DOCUMENT, BOOK, CHECKLIST, SETTINGS, LINK, TEXT, TRANSLATE, KEYBOARD,
        ADD, EDIT, TRASH, REFRESH, SIDEBAR, CHECK, ALERT
    }

    static Icon icon(Symbol symbol) {
        return new OutlineIcon(symbol, 16, false);
    }

    static void tabIcon(JTabbedPane tabs, int index, Symbol symbol) {
        tabs.setIconAt(index, icon(symbol));
        tabs.setDisabledIconAt(index, new OutlineIcon(symbol, 16, false, true));
    }

    static void withIcon(AbstractButton button, Symbol symbol) {
        button.setIcon(new OutlineIcon(symbol, 17, false));
        button.setIconTextGap(8);
    }

    static Icon tileIcon(Symbol symbol) {
        return new OutlineIcon(symbol, 38, true);
    }

    private static final class OutlineIcon implements Icon {
        private final Symbol symbol;
        private final int size;
        private final boolean tile;
        private final boolean disabled;

        OutlineIcon(Symbol symbol, int size, boolean tile) {
            this(symbol, size, tile, false);
        }

        OutlineIcon(Symbol symbol, int size, boolean tile, boolean disabled) {
            this.symbol = symbol;
            this.size = size;
            this.tile = tile;
            this.disabled = disabled;
        }

        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }

        public void paintIcon(Component owner, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int glyph = tile ? 22 : size;
            if (tile) {
                g.setColor(ACCENT_LIGHT);
                g.fillRoundRect(0, 0, size, size, 12, 12);
                g.translate((size - glyph) / 2.0, (size - glyph) / 2.0);
            }
            g.scale(glyph / 24.0, glyph / 24.0);
            g.setColor((disabled || !owner.isEnabled()) ? TEXT_DISABLED : tile ? ACCENT : owner.getForeground());
            g.setStroke(new BasicStroke(1.75f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (symbol) {
                case HOME:
                    line(g, 3, 11, 12, 4, 21, 11);
                    line(g, 6, 10, 6, 20, 18, 20, 18, 10);
                    line(g, 10, 20, 10, 14, 14, 14, 14, 20);
                    break;
                case LIST:
                    for (int row = 5; row <= 19; row += 7) {
                        g.fillRoundRect(3, row - 1, 3, 3, 2, 2);
                        g.drawLine(9, row, 21, row);
                    }
                    break;
                case DOCUMENT:
                    g.drawRoundRect(5, 3, 14, 18, 3, 3);
                    for (int row = 8; row <= 16; row += 4) g.drawLine(8, row, 16, row);
                    break;
                case BOOK:
                    g.drawRoundRect(2, 5, 10, 14, 3, 3);
                    g.drawRoundRect(12, 5, 10, 14, 3, 3);
                    break;
                case CHECKLIST:
                    g.drawRoundRect(3, 3, 18, 18, 4, 4);
                    line(g, 7, 12, 10, 15, 17, 8);
                    break;
                case SETTINGS:
                    for (int column = 5; column <= 19; column += 7) {
                        int slider = column == 12 ? 15 : 9;
                        g.drawLine(column, 3, column, slider - 2);
                        g.drawLine(column, slider + 2, column, 21);
                        g.drawLine(column - 2, slider, column + 2, slider);
                    }
                    break;
                case LINK:
                    g.rotate(-Math.PI / 4, 12, 12);
                    g.drawRoundRect(2, 8, 9, 8, 7, 7);
                    g.drawRoundRect(13, 8, 9, 8, 7, 7);
                    g.drawLine(7, 12, 17, 12);
                    break;
                case TEXT:
                    line(g, 5, 7, 5, 4, 19, 4, 19, 7);
                    g.drawLine(12, 4, 12, 20);
                    g.drawLine(8, 20, 16, 20);
                    break;
                case TRANSLATE:
                    g.drawOval(3, 3, 18, 18);
                    g.drawOval(8, 3, 8, 18);
                    g.drawLine(3, 12, 21, 12);
                    break;
                case KEYBOARD:
                    g.drawRoundRect(2, 5, 20, 14, 4, 4);
                    for (int column = 6; column <= 18; column += 4) g.fillOval(column - 1, 9, 2, 2);
                    g.drawLine(7, 15, 17, 15);
                    break;
                case ADD:
                    g.drawLine(12, 4, 12, 20);
                    g.drawLine(4, 12, 20, 12);
                    break;
                case EDIT:
                    line(g, 4, 20, 5, 15, 16, 4, 20, 8, 9, 19, 4, 20);
                    g.drawLine(14, 6, 18, 10);
                    break;
                case TRASH:
                    g.drawLine(3, 6, 21, 6);
                    line(g, 6, 6, 7, 21, 17, 21, 18, 6);
                    line(g, 9, 6, 9, 3, 15, 3, 15, 6);
                    break;
                case REFRESH:
                    g.drawArc(4, 4, 16, 16, 38, 293);
                    line(g, 20, 3, 20, 8, 15, 8);
                    break;
                case SIDEBAR:
                    g.drawRoundRect(3, 5, 18, 14, 4, 4);
                    g.drawLine(9, 5, 9, 19);
                    break;
                case CHECK:
                    line(g, 4, 12, 9, 17, 20, 6);
                    break;
                case ALERT:
                    g.drawOval(3, 3, 18, 18);
                    g.drawLine(12, 7, 12, 13);
                    g.fillOval(11, 16, 2, 2);
                    break;
            }
            g.dispose();
        }

        private static void line(Graphics2D g, int... points) {
            java.awt.geom.Path2D path = new java.awt.geom.Path2D.Float();
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
            g.draw(path);
        }
    }

    static JCheckBox settingCheckBox(String text) {
        JCheckBox box = new JCheckBox(text);
        box.setUI(new javax.swing.plaf.basic.BasicCheckBoxUI());
        box.setFont(FONT_BODY);
        box.setForeground(TEXT_PRIMARY);
        Icon mark = new CheckBoxMark();
        box.setIcon(mark);
        box.setSelectedIcon(mark);
        box.setDisabledIcon(mark);
        box.setDisabledSelectedIcon(mark);
        box.setIconTextGap(11);
        box.setRolloverEnabled(true);
        box.setOpaque(true);
        Border padding = BorderFactory.createEmptyBorder(9, 12, 9, 12);
        Runnable style = () -> {
            boolean selected = box.isSelected();
            boolean active = box.isEnabled();
            box.setBackground(active && (selected || box.getModel().isRollover()) ? ACCENT_LIGHT : BG_PANEL);
            Color outline = box.hasFocus() ? BORDER_FOCUS : active && selected ? ACCENT : BORDER_LIGHT;
            box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(outline, 1, true), padding));
            box.repaint();
        };
        box.setBorderPainted(true);
        box.setFocusPainted(false);
        box.getModel().addChangeListener(event -> style.run());
        box.addFocusListener(new CheckBoxFocus(style));
        style.run();
        return box;
    }

    private static final class CheckBoxFocus extends java.awt.event.FocusAdapter {
        private final Runnable update;

        CheckBoxFocus(Runnable update) { this.update = update; }
        @Override public void focusGained(java.awt.event.FocusEvent event) { update.run(); }
        @Override public void focusLost(java.awt.event.FocusEvent event) { update.run(); }
    }

    private static final class CheckBoxMark implements Icon {
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }

        public void paintIcon(Component owner, Graphics graphics, int x, int y) {
            JCheckBox box = (JCheckBox) owner;
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color stroke = box.isEnabled() ? ACCENT : TEXT_DISABLED;
            g.setColor(box.isSelected() ? stroke : BG_PANEL);
            g.fillRoundRect(1, 1, 18, 18, 6, 6);
            g.setColor(stroke);
            g.drawRoundRect(1, 1, 18, 18, 6, 6);
            if (box.isSelected()) {
                g.setColor(TEXT_ON_ACCENT);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                OutlineIcon.line(g, 5, 10, 9, 14, 15, 6);
            }
            g.dispose();
        }
    }

    private enum ButtonKind { PRIMARY, SECONDARY, DANGER }

    /** Rounded, tactile button with clear hover, pressed, disabled, and focus states. */
    private static final class ThemedButton extends JButton {
        private static final int ARC = 10;
        private final ButtonKind kind;
        private boolean hovered;

        ThemedButton(String text, ButtonKind kind) {
            super(text);
            this.kind = kind;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e)  { hovered = false; repaint(); }
            });
            setUI(new BasicButtonUI() {
                @Override
                protected void paintFocus(Graphics g, AbstractButton b, Rectangle viewRect,
                                          Rectangle textRect, Rectangle iconRect) {
                    // Focus ring is painted cleanly inside paintComponent.
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean pressed = getModel().isArmed() && getModel().isPressed();
            boolean enabled = isEnabled();

            Color fill;
            Color stroke = null;
            if (!enabled) {
                fill = (kind == ButtonKind.PRIMARY) ? new Color(0x9BAFA7) : BG_TABLE_ALT;
                if (kind != ButtonKind.PRIMARY) {
                    stroke = BORDER_LIGHT;
                }
            } else if (kind == ButtonKind.PRIMARY) {
                fill = pressed ? new Color(0x16293E) : (hovered ? ACCENT_HOVER : ACCENT);
            } else if (kind == ButtonKind.DANGER) {
                fill = pressed ? new Color(0xF5D9D0) : (hovered ? new Color(0xFCEEE9) : BG_PANEL);
                stroke = BORDER_FOCUS;
            } else {
                fill = pressed ? SELECTION_BG : (hovered ? ACCENT_LIGHT : BG_PANEL);
                stroke = hovered ? ACCENT : BORDER_LIGHT;
            }

            g2.setColor(fill);
            g2.fillRoundRect(1, 1, w - 2, h - 2, ARC, ARC);

            if (stroke != null) {
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, ARC, ARC);
            }

            if (isFocusOwner()) {
                g2.setColor(kind == ButtonKind.PRIMARY ? FOCUS_HAZE : BORDER_FOCUS);
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawRoundRect(3, 3, w - 7, h - 7, Math.max(4, ARC - 2), Math.max(4, ARC - 2));
            }
            g2.dispose();

            super.paintComponent(g);
        }
    }

    static void styleWorkspaceTabs(JTabbedPane tabs) {
        styleWorkspaceTabs(tabs, false);
    }

    static void styleWorkspaceTabs(JTabbedPane tabs, boolean fillWidth) {
        tabs.setFont(FONT_BUTTON.deriveFont(15f));
        tabs.setBackground(BG_PAGE);
        tabs.setForeground(TEXT_PRIMARY);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(8, 12, 8, 12);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
            }

            @Override protected int calculateTabWidth(int placement, int index, FontMetrics metrics) {
                int natural = super.calculateTabWidth(placement, index, metrics);
                if (!fillWidth) return natural;
                Insets outer = tabPane.getInsets();
                Insets strip = getTabAreaInsets(placement);
                int available = tabPane.getWidth() - outer.left - outer.right - strip.left - strip.right;
                int count = tabPane.getTabCount();
                int total = 0;
                int widest = 0;
                for (int tab = 0; tab < count; tab++) {
                    int width = super.calculateTabWidth(placement, tab, metrics);
                    total += width;
                    widest = Math.max(widest, width);
                }
                if (available >= count * widest) return available / count + (index < available % count ? 1 : 0);
                int extra = available - total;
                return extra > 0 ? natural + extra / count + (index < extra % count ? 1 : 0) : natural;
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

    /** Lapis binding with a blind-stamped eight-point star lattice. */
    static JPanel bindingHeader() {
        return new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                int w = getWidth(), h = getHeight();
                g.setPaint(new GradientPaint(0, 0, ACCENT, w, h, new Color(0x314E68)));
                g.fillRect(0, 0, w, h);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(240, 211, 161, 26));
                for (int x = w / 2 - 124; x < w / 2 + 125; x += 44) {
                    for (int y = -22; y < h + 22; y += 44) {
                        g.drawRect(x - 15, y - 15, 30, 30);
                        g.rotate(Math.PI / 4, x, y);
                        g.drawRect(x - 15, y - 15, 30, 30);
                        g.rotate(-Math.PI / 4, x, y);
                    }
                }
                g.setColor(new Color(0xC09A62));
                g.fillRect(0, h - 2, w, 2);
                g.dispose();
            }
        };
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
        caption.setForeground(TEXT_SECONDARY);
        caption.setHorizontalAlignment(SwingConstants.LEFT);
        labels.add(title, BorderLayout.CENTER);
        if (subtitle != null) labels.add(caption, BorderLayout.SOUTH);

        JPanel header = bindingHeader();
        title.setForeground(TEXT_ON_ACCENT);
        caption.setForeground(FOCUS_HAZE);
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
        lbl.setForeground(TEXT_PRIMARY);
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

    /** Stack the saved question list above its editor when the workspace narrows. */
    static void adaptQuestionEditor(JSplitPane split) {
        split.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                int orientation = split.getWidth() < 700 ? JSplitPane.VERTICAL_SPLIT : JSplitPane.HORIZONTAL_SPLIT;
                if (split.getOrientation() != orientation) {
                    split.setOrientation(orientation);
                    split.setDividerLocation(orientation == JSplitPane.VERTICAL_SPLIT ? 0.28 : 0.40);
                    split.revalidate();
                }
            }
        });
    }

    /** Style a JScrollPane to look clean with slim scrollbars and smooth scrolling. */
    public static void styleScrollPane(JScrollPane sp) {
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG_LIST);
        applySlimScrollBars(sp);
    }

    /** Apply slim, unobtrusive scrollbars and smooth wheel speed to any JScrollPane. */
    public static void applySlimScrollBars(JScrollPane sp) {
        if (sp == null) {
            return;
        }
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getHorizontalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
    }

    private static final class SlimScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = BORDER_LIGHT;
            thumbDarkShadowColor = BORDER_LIGHT;
            thumbHighlightColor = BORDER_LIGHT;
            thumbLightShadowColor = BORDER_LIGHT;
            trackColor = BG_PAGE;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            return (scrollbar.getOrientation() == JScrollBar.VERTICAL)
                    ? new Dimension(8, super.getPreferredSize(c).height)
                    : new Dimension(super.getPreferredSize(c).width, 8);
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(BG_PAGE);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging || isThumbRollover() ? TEXT_SECONDARY : BORDER_LIGHT);
            g2.fillRoundRect(thumbBounds.x + 1, thumbBounds.y + 1,
                    Math.max(2, thumbBounds.width - 2), Math.max(2, thumbBounds.height - 2), 6, 6);
            g2.dispose();
        }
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

        for (String key : new String[]{"Label.font", "TextField.font", "TextArea.font", "ComboBox.font",
                "Table.font", "List.font", "CheckBox.font", "RadioButton.font", "TitledBorder.font"}) {
            UIManager.put(key, new javax.swing.plaf.FontUIResource(FONT_BODY));
        }
        UIManager.put("TabbedPane.contentAreaColor", BG_PANEL);
        UIManager.put("CheckBox.background", BG_PANEL);
        UIManager.put("RadioButton.background", BG_PANEL);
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
