package com.playwa.ui;

import com.playwa.model.Rarity;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Warna, font, dan komponen kustom bertema dark fantasy.
 * Font dipilih otomatis: kalau font utama tidak ada di komputer, dipakai cadangannya
 * (jadi tampilan tetap rapi di Windows, macOS, maupun Linux).
 */
public final class Theme {
    private Theme() {}

    // ---- Warna ----
    public static final Color BG = new Color(0x090B10);
    public static final Color SIDE = new Color(0x0D1017);

    public static final Color PANEL = new Color(0x151923);
    public static final Color PANEL2 = new Color(0x1D2330);
    public static final Color SURFACE = new Color(0x10151F);

    public static final Color LINE = new Color(0x303849);
    public static final Color TEXT = new Color(0xF0EDE5);
    public static final Color MUTED = new Color(0x969EAE);

    public static final Color GOLD = new Color(0xE5B957);
    public static final Color GOLD_DARK = new Color(0x332A19);

    public static final Color HP = new Color(0xE45B62);
    public static final Color STA = new Color(0x55C58A);
    public static final Color EXP = new Color(0xA78BFA);

    public static final Color RED = new Color(0x45242B);
    public static final Color GREEN = new Color(0x19392F);
    public static final Color BLUE = new Color(0x202F4B);
    public static final Color PURPLE = new Color(0x30264B);

    public static final Color SUCCESS = new Color(0x70C99A);
    public static final Color WARNING = new Color(0xE8B96A);

    // ---- Font: judul pakai serif (kesan fantasi), isi pakai sans-serif yang mudah dibaca ----
    private static final Set<String> INSTALLED = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
    public static final String SERIF = pick(Font.SERIF, "Georgia", "Palatino Linotype", "Book Antiqua", "Cambria");
    public static final String SANS = pick(Font.SANS_SERIF, "Inter", "Segoe UI Variable", "Segoe UI", "Roboto", "Arial");

    public static final Font TITLE = new Font(SERIF, Font.BOLD, 32), H2 = new Font(SERIF, Font.BOLD, 22),
            BODY = new Font(SANS, Font.PLAIN, 16), BOLD = new Font(SANS, Font.BOLD, 16),
            SMALL = new Font(SANS, Font.PLAIN, 15), BIG = new Font(SANS, Font.BOLD, 26);

    /** Font judul dengan ukuran bebas (dipakai logo dan lambang). */
    public static Font serif(int style, int size) { return new Font(SERIF, style, size); }

    /** Font isi dengan ukuran bebas. */
    public static Font sans(int style, int size) { return new Font(SANS, style, size); }

    private static String pick(String fallback, String... wanted) {
        for (String f : wanted) if (INSTALLED.contains(f)) return f;
        return fallback;
    }

    public static void install() {
        UIManager.put("Button.disabledText", new Color(0x6A6E7A));
        UIManager.put("Button.font", BOLD);
        UIManager.put("Label.font", BODY);
        UIManager.put("TextField.font", BODY);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("TextArea.font", BODY);
        UIManager.put("TextPane.font", BODY);
        UIManager.put("EditorPane.font", BODY);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("ComboBox.background", PANEL2);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", GOLD_DARK);
        UIManager.put("ComboBox.selectionForeground", GOLD);
        UIManager.put("CheckBox.font", BODY);
        UIManager.put("RadioButton.font", BODY);
        UIManager.put("List.font", BODY);
        UIManager.put("List.background", PANEL);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", GOLD_DARK);
        UIManager.put("List.selectionForeground", GOLD);
        UIManager.put("Menu.font", BODY);
        UIManager.put("MenuItem.font", BODY);
        UIManager.put("Table.font", BODY);
        UIManager.put("TableHeader.font", BOLD);
        UIManager.put("TitledBorder.font", H2);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BOLD);
        UIManager.put("ToolTip.background", PANEL2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", SMALL);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(4, 8, 4, 8)));
    }

    public static JPanel background() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);
        panel.setOpaque(true);
        return panel;
    }

    public static Color rarity(Rarity r) {
        return switch (r) {
            case COMMON -> new Color(0xD0D0D0); case UNCOMMON -> new Color(0x5FD38D); case RARE -> new Color(0x5AA2FF);
            case EPIC -> new Color(0xB57BFF); case LEGENDARY -> new Color(0xFFB347);
        };
    }

    static void smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text); l.setFont(font); l.setForeground(color); return l;
    }

    /** Ikon vektor kecil agar simbol UI tidak bergantung pada font emoji sistem. */
    public static Icon icon(String name, Color color, int size) {
        return new GlyphIcon(name, color, size);
    }

    private static final class GlyphIcon implements Icon {
        private final String name;
        private final Color color;
        private final int size;

        private GlyphIcon(String name, Color color, int size) {
            this.name = name;
            this.color = color;
            this.size = size;
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(size / 18.0, size / 18.0);
            smooth(g);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (name) {
                case "sword", "weapon" -> {
                    g.drawLine(4, 14, 13, 5);
                    g.drawLine(10, 4, 14, 8);
                    g.drawLine(8, 10, 12, 14);
                    g.drawLine(6, 12, 9, 15);
                    g.fillOval(3, 13, 3, 3);
                }
                case "shield" -> {
                    Polygon shield = new Polygon(new int[]{9, 15, 14, 12, 9, 6, 4, 3},
                            new int[]{2, 4, 10, 14, 17, 14, 10, 4}, 8);
                    g.drawPolygon(shield);
                    g.drawLine(9, 5, 9, 13);
                }
                case "bag", "inventory" -> {
                    g.drawRoundRect(3, 7, 12, 9, 2, 2);
                    g.drawArc(6, 3, 6, 7, 0, 180);
                    g.drawLine(7, 10, 7, 12);
                    g.drawLine(11, 10, 11, 12);
                }
                case "shop" -> {
                    g.drawOval(2, 2, 14, 14);
                    g.drawOval(5, 5, 8, 8);
                    g.drawLine(9, 6, 9, 12);
                }
                case "hammer", "crafting" -> {
                    g.drawLine(6, 13, 13, 6);
                    g.drawLine(9, 4, 15, 10);
                    g.drawLine(11, 3, 16, 8);
                    g.drawLine(4, 15, 6, 17);
                }
                case "account" -> {
                    g.drawOval(6, 2, 6, 6);
                    g.drawArc(3, 8, 12, 10, 0, 180);
                    g.drawLine(3, 13, 3, 15);
                    g.drawLine(15, 13, 15, 15);
                }
                case "compass" -> {
                    g.drawOval(2, 2, 14, 14);
                    Polygon needle = new Polygon(new int[]{11, 13, 7, 5}, new int[]{4, 7, 13, 11}, 4);
                    g.fillPolygon(needle);
                }
                case "rest" -> {
                    g.drawLine(3, 14, 15, 14);
                    g.drawLine(5, 11, 9, 14);
                    g.drawLine(9, 14, 13, 11);
                    g.drawLine(7, 9, 9, 6);
                    g.drawLine(9, 6, 11, 9);
                }
                case "helmet" -> {
                    g.drawArc(3, 3, 12, 12, 0, 180);
                    g.drawLine(3, 9, 15, 9);
                    g.drawLine(5, 9, 5, 14);
                    g.drawLine(13, 9, 13, 14);
                    g.drawLine(5, 14, 13, 14);
                }
                case "armor", "chest" -> {
                    Polygon shield = new Polygon(new int[]{3, 9, 15, 14, 11, 9, 7, 4},
                            new int[]{4, 2, 4, 11, 15, 17, 15, 11}, 8);
                    g.drawPolygon(shield);
                }
                case "boots" -> {
                    g.drawLine(5, 3, 5, 11);
                    g.drawLine(5, 11, 3, 14);
                    g.drawLine(3, 14, 9, 14);
                    g.drawLine(12, 3, 12, 10);
                    g.drawLine(12, 10, 10, 13);
                    g.drawLine(10, 13, 16, 13);
                }
                case "book" -> {
                    g.drawRoundRect(3, 3, 12, 13, 2, 2);
                    g.drawLine(9, 4, 9, 15);
                    g.drawLine(5, 6, 7, 6);
                    g.drawLine(11, 6, 13, 6);
                    g.drawLine(5, 9, 7, 9);
                    g.drawLine(11, 9, 13, 9);
                }
                case "potion" -> {
                    g.drawLine(7, 2, 11, 2);
                    g.drawLine(8, 2, 8, 6);
                    g.drawLine(10, 2, 10, 6);
                    g.drawLine(8, 6, 5, 9);
                    g.drawLine(10, 6, 13, 9);
                    g.drawRoundRect(4, 8, 10, 8, 2, 2);
                    g.drawLine(6, 12, 12, 12);
                }
                default -> {
                    Polygon star = new Polygon(new int[]{9, 11, 16, 11, 9, 7, 2, 7},
                            new int[]{2, 7, 9, 11, 16, 11, 9, 7}, 8);
                    g.drawPolygon(star);
                }
            }
            g.dispose();
        }
    }

    /** Kolom input: garis tipis, berubah emas saat sedang diisi. */
    public static void style(JTextField f) {
        f.setFont(BODY); f.setForeground(TEXT); f.setCaretColor(GOLD); f.setBackground(new Color(0x07080A));
        f.setSelectionColor(new Color(0x5A4719)); f.setSelectedTextColor(TEXT);
        Runnable idle = () -> f.setBorder(fieldBorder(LINE));
        idle.run();
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.setBorder(fieldBorder(GOLD)); }
            @Override public void focusLost(FocusEvent e) { idle.run(); }
        });
    }

    /** Dropdown (JComboBox) dark fantasy dengan jarak lega & scrollbar modern. */
    public static <T> void style(JComboBox<T> box) {
        box.setFont(BODY);
        box.setForeground(TEXT);
        box.setBackground(PANEL2);
        box.setFocusable(false);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                new EmptyBorder(6, 12, 6, 10)
        ));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
            ) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(BODY);
                lbl.setBorder(new EmptyBorder(7, 12, 7, 12));
                if (index == -1) {
                    lbl.setOpaque(false);
                    lbl.setForeground(TEXT);
                } else {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? GOLD_DARK : PANEL);
                    lbl.setForeground(isSelected ? GOLD : TEXT);
                }
                return lbl;
            }
        });
        box.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton("▾");
                arrow.setFont(sans(Font.BOLD, 13));
                arrow.setForeground(GOLD);
                arrow.setBackground(PANEL2);
                arrow.setContentAreaFilled(false);
                arrow.setBorderPainted(false);
                arrow.setFocusPainted(false);
                arrow.setBorder(new EmptyBorder(0, 6, 0, 4));
                return arrow;
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected JScrollPane createScroller() {
                        JScrollPane sp = super.createScroller();
                        applyScrollBarTheme(sp, 6, 3);
                        return sp;
                    }
                };
                popup.setBorder(BorderFactory.createLineBorder(GOLD_DARK, 1));
                popup.setBackground(PANEL);
                return popup;
            }
        });
    }

    private static javax.swing.border.Border fieldBorder(Color line) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(line), new EmptyBorder(8, 10, 8, 10));
    }

    /** ScrollPane dengan scrollbar kapsul modern dan jarak lega dari kartu di sebelah kirinya. */
    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        applyScrollBarTheme(sp, 12, 4);
        return sp;
    }

    /** Menerapkan UI scrollbar modern dengan jarak padding kiri-kanan agar tidak menempel card. */
    public static void applyScrollBarTheme(JScrollPane sp, int leftGapFromCards, int rightEdgeGap) {
        if (sp == null) return;
        JScrollBar vBar = sp.getVerticalScrollBar();
        if (vBar == null) return;

        int thumbTrackWidth = 8;
        int totalWidth = leftGapFromCards + thumbTrackWidth + rightEdgeGap;
        vBar.setOpaque(false);
        vBar.setPreferredSize(new Dimension(totalWidth, 0));
        vBar.setBorder(new EmptyBorder(4, leftGapFromCards, 4, rightEdgeGap));

        final boolean[] trackHovered = {false};
        vBar.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { trackHovered[0] = true; vBar.repaint(); }
            @Override public void mouseExited(MouseEvent e) { trackHovered[0] = false; vBar.repaint(); }
        });

        vBar.setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() {
                thumbColor = LINE;
                trackColor = new Color(0, 0, 0, 0);
            }
            @Override protected JButton createDecreaseButton(int o) { return zero(); }
            @Override protected JButton createIncreaseButton(int o) { return zero(); }
            private JButton zero() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !scrollbar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                int trackW = Math.max(4, r.width);
                int trackX = r.x + (r.width - trackW) / 2;
                g2.setColor(trackHovered[0] || isDragging
                        ? new Color(29, 35, 48, 210)
                        : new Color(21, 25, 35, 135));
                g2.fillRoundRect(trackX, r.y, trackW, r.height, trackW, trackW);
                g2.dispose();
            }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !scrollbar.isEnabled()) return;
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                boolean active = isThumbRollover() || isDragging || trackHovered[0];
                int thumbW = Math.max(4, r.width);
                int thumbX = r.x + (r.width - thumbW) / 2;
                int thumbH = Math.max(28, r.height);
                int thumbY = Math.min(r.y, Math.max(0, r.y + r.height - thumbH));

                if (isDragging) {
                    g2.setColor(GOLD);
                } else if (isThumbRollover() || trackHovered[0]) {
                    g2.setColor(new Color(0xC99E44));
                } else {
                    g2.setColor(new Color(0x465168));
                }
                g2.fillRoundRect(thumbX, thumbY, thumbW, thumbH, thumbW, thumbW);

                if (active) {
                    g2.setColor(new Color(255, 255, 255, 55));
                    g2.drawRoundRect(thumbX, thumbY, thumbW - 1, thumbH - 1, thumbW, thumbW);
                }
                g2.dispose();
            }
        });
    }

    /** Isi area scroll yang mengikuti lebar jendela (tidak muncul scroll horizontal). */
    public static class ScrollBody extends JPanel implements Scrollable {
        public ScrollBody(LayoutManager lm) { super(lm); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Panel kartu bersudut membulat, dengan opsi garis aksen di kiri dan garis putus-putus. */
    public static class Card extends JPanel {
        private final Color fill; private Color stripe; private boolean dashed;
        public Card(LayoutManager lm, Color fill, int pad) {
            super(lm); this.fill = fill; setOpaque(false); setBorder(new EmptyBorder(pad, pad, pad, pad));
        }
        public Card stripe(Color c) {
            stripe = c; Insets i = getBorder().getBorderInsets(this);
            setBorder(new EmptyBorder(i.top, i.left + 4, i.bottom, i.right)); return this;
        }
        public Card dashed() { dashed = true; return this; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); smooth(g2);
            int w = getWidth(), h = getHeight();
            // digeser 0,5 px supaya garis tepi 1 px tajam (tidak blur di dua piksel)
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 16, 16);
            if (!dashed) {
                // sedikit lebih terang di bagian atas supaya kartu terasa punya kedalaman
                g2.setPaint(new GradientPaint(0, 0, lighter(fill, 8), 0, h, fill)); g2.fill(shape);
            }
            g2.setColor(LINE);
            if (dashed) g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
            g2.draw(shape);
            if (stripe != null) {
                // Garis aksen: batang kecil berujung bulat, di-inset dari sudut kartu.
                // Tidak pakai clip (clip Java2D tidak anti-alias -> ujungnya bergerigi / keluar lengkungan).
                g2.setStroke(new BasicStroke(1f));
                int inset = 10;
                g2.setColor(stripe);
                g2.fill(new RoundRectangle2D.Float(0.5f, inset, 4f, Math.max(0, h - inset * 2), 4f, 4f));
            }
            g2.dispose();
        }
    }

    private static Color lighter(Color c, int amount) {
        return new Color(Math.min(255, c.getRed() + amount), Math.min(255, c.getGreen() + amount), Math.min(255, c.getBlue() + amount));
    }

    public static class Btn extends JButton {
        private Color base;
        private boolean hover;
        private boolean pressed;
        private boolean selected;

        public Btn(String text, Color base) {
            super(text);
            this.base = base;

            setFont(BOLD);
            setForeground(TEXT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        public void setBase(Color color) {
            base = color;
            repaint();
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);

            Color color;

            if (!isEnabled()) {
                color = new Color(0x1C1F28);
            } else if (pressed) {
                color = base.darker();
            } else if (selected) {
                color = GOLD_DARK;
            } else if (hover) {
                color = base.brighter();
            } else {
                color = base;
            }

            g2.setColor(color);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

            if (selected) {
                g2.setColor(new Color(
                        GOLD.getRed(),
                        GOLD.getGreen(),
                        GOLD.getBlue(),
                        100
                ));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12));
                // garis aksen digambar setelah border, di-inset dari sudut supaya tidak keluar lengkungan
                g2.setColor(GOLD);
                int inset = 10;
                g2.fill(new RoundRectangle2D.Float(0.5f, inset, 4f, Math.max(0, getHeight() - inset * 2), 4f, 4f));
            } else if (isEnabled() && hover) {
                g2.setColor(new Color(
                        GOLD.getRed(),
                        GOLD.getGreen(),
                        GOLD.getBlue(),
                        120
                ));
                g2.drawRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        12, 12
                );
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class Bar extends JComponent {
        private final Color color; private double value;
        public Bar(Color color) { this.color = color; setPreferredSize(new Dimension(130, 10)); }
        public void set(int cur, int max) { value = max <= 0 ? 0 : Math.min(1, (double) cur / max); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); smooth(g2);
            int h = getHeight(), w = getWidth();
            g2.setColor(new Color(0x06070A)); g2.fillRoundRect(0, 0, w, h, h, h);
            if (value > 0) {
                int fw = Math.max(h, (int) (w * value));
                g2.setPaint(new GradientPaint(0, 0, color.darker(), w, 0, color));
                g2.fillRoundRect(0, 0, fw, h, h, h);
                g2.setColor(new Color(255, 255, 255, 45)); // kilau tipis di separuh atas bar
                g2.fillRoundRect(2, 1, Math.max(0, fw - 4), Math.max(1, h / 2 - 1), h, h);
            }
            g2.setColor(LINE); g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            g2.dispose();
        }
    }

    /** Label kecil berbentuk pil (untuk rarity, badge "Terpasang", dan sejenisnya). */
    public static class Pill extends JComponent {
        private final String text; private final Color color;
        public Pill(String text, Color color) {
            this.text = text; this.color = color;
            FontMetrics fm = getFontMetrics(SMALL.deriveFont(Font.BOLD, 13f));
            setPreferredSize(new Dimension(fm.stringWidth(text) + 20, 24));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); smooth(g2);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 140));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setFont(SMALL.deriveFont(Font.BOLD, 14f)); g2.setColor(color);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    /** Garis pemisah tipis dengan pudar emas di tengah. */
    public static class Divider extends JComponent {
        public Divider() { setPreferredSize(new Dimension(10, 2)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 2)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            Color gold = new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 150), none = new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 0);
            g2.setPaint(new GradientPaint(0, 0, none, w / 2f, 0, gold)); g2.fillRect(0, 0, w / 2, 1);
            g2.setPaint(new GradientPaint(w / 2f, 0, gold, w, 0, none)); g2.fillRect(w / 2, 0, w - w / 2, 1);
            g2.dispose();
        }
    }

    /** Papan catatan petualangan. */
    public static class Log extends Card {
        private final JTextPane pane = new JTextPane();
        private final StyledDocument doc = pane.getStyledDocument();
        private boolean fresh = true;

        public Log(String title) {
            super(new BorderLayout(0, 10), PANEL, 16);
            setPreferredSize(new Dimension(400, 180));
            setMinimumSize(new Dimension(0, 160));
            JPanel head = new JPanel(new BorderLayout(0, 8)); head.setOpaque(false);
            head.add(label(title, H2, TEXT), BorderLayout.NORTH); head.add(new Divider(), BorderLayout.SOUTH);
            add(head, BorderLayout.NORTH);
            pane.setEditable(false); pane.setOpaque(false); pane.setFocusable(false);
            pane.setFont(sans(Font.PLAIN, 16)); pane.setForeground(TEXT);
            pane.setMargin(new Insets(4, 3, 4, 8));
            write("Petualanganmu akan tercatat di sini.", MUTED, false, 0f, false);
            add(scroll(pane), BorderLayout.CENTER);
        }

        private void begin() { if (fresh) { pane.setText(""); fresh = false; } }

        private static Color blend(Color a, Color b, double k) {
            return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * k), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * k));
        }

        /** Warna baris menurut isinya: serangan kita, serangan musuh, kemenangan, atau kekalahan. */
        private static Color tone(String line) {
            String s = line.toLowerCase();
            if (s.contains("tumbang") || s.contains("ambruk") || s.contains("tak bergerak") || s.contains("dungeon selesai") || s.contains("segar")) return SUCCESS;
            if (s.contains("gugur") || s.contains("roboh") || s.contains("menggelap") || s.contains("lemas") || s.contains("kalah") || s.contains("jebakan")) return HP;
            if (line.contains("(-")) {
                boolean ours = s.startsWith("kamu menebas") || s.startsWith("serangan telak") || s.contains("terhuyung") || s.startsWith("kamu menyerbu");
                return ours ? TEXT : new Color(0xF08A8F);
            }
            return new Color(0xB9BFCC);
        }

        private void write(String text, Color color, boolean bold, float above, boolean animate) {
            try {
                int start = doc.getLength();
                SimpleAttributeSet a = new SimpleAttributeSet();
                StyleConstants.setForeground(a, animate ? PANEL : color); StyleConstants.setBold(a, bold);
                StyleConstants.setFontFamily(a, SANS); StyleConstants.setFontSize(a, 16);
                doc.insertString(start, text + "\n", a);
                SimpleAttributeSet p = new SimpleAttributeSet();
                StyleConstants.setSpaceAbove(p, above); StyleConstants.setSpaceBelow(p, 7f);
                StyleConstants.setLineSpacing(p, 0.08f);
                doc.setParagraphAttributes(start, text.length() + 1, p, false);
                pane.setCaretPosition(doc.getLength());
                if (animate) fade(start, text.length(), color);
            } catch (BadLocationException ignored) { }
        }

        /** Satu-satunya animasi: teks muncul perlahan (fade-in) selama sekitar 0,3 detik. */
        private void fade(int start, int len, Color target) {
            int[] step = {0};
            javax.swing.Timer t = new javax.swing.Timer(45, null);
            t.addActionListener(e -> {
                double k = Math.min(1, ++step[0] / 7.0);
                SimpleAttributeSet a = new SimpleAttributeSet(); StyleConstants.setForeground(a, blend(PANEL, target, k));
                doc.setCharacterAttributes(start, len, a, false);
                if (k >= 1) t.stop();
            });
            t.start();
        }

        /** Memutar adegan baris demi baris, lalu hadiah di akhir. */
        public void play(String header, List<String> story, List<String> summary, Runnable done) {
            begin();
            List<Runnable> steps = new ArrayList<>(); List<Integer> delays = new ArrayList<>();
            steps.add(() -> write(header.toUpperCase(), GOLD, true, 12f, true)); delays.add(0);
            for (String l : story) { steps.add(() -> write(l, tone(l), false, 0f, true)); delays.add(600 + Math.min(900, l.length() * 12)); }
            if (!summary.isEmpty()) {
                steps.add(() -> write("HASIL", SUCCESS, true, 12f, true)); delays.add(1100);
                for (String l : summary) {
                    boolean gold = l.startsWith("+") || l.startsWith("LEVEL");
                    steps.add(() -> write(l, gold ? GOLD : TEXT, l.startsWith("LEVEL"), 0f, true)); delays.add(450);
                }
            }
            int[] i = {0};
            javax.swing.Timer t = new javax.swing.Timer(0, null);
            t.addActionListener(e -> {
                if (i[0] >= steps.size()) { t.stop(); done.run(); return; }
                steps.get(i[0]).run(); i[0]++;
                t.setDelay(i[0] < steps.size() ? delays.get(i[0]) : 700);
            });
            t.start();
        }

        /** Catatan instan tanpa animasi (misalnya untuk Rest). */
        public void add(String header, List<String> lines) {
            begin();
            write(header.toUpperCase(), GOLD, true, 12f, false);
            lines.forEach(l -> write(l, tone(l), false, 0f, false));
        }
    }
}
