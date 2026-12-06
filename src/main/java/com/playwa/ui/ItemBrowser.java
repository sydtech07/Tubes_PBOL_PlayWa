package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Daftar item berbentuk kartu.
 * Digunakan oleh halaman Inventory, Shop, dan Crafting.
 */
public class ItemBrowser extends JPanel implements Page {

    public record Entry(
            String name,
            String category,
            String info,
            Color color,
            String badge,
            String price,
            String button,
            boolean enabled,
            Runnable action
    ) {}

    private static final String[] CATS = {
            "Semua",
            "Senjata",
            "Armor",
            "Makanan",
            "Potion",
            "Material"
    };

    private final Supplier<List<Entry>> source;
    private final JScrollPane scroll;
    private final PageTransitionPanel contentTransition = new PageTransitionPanel(new BorderLayout());

    private final JPanel grid = new JPanel(
            new GridLayout(0, 3, 14, 14)
    );
    private int gridColumns = 3;

    private final JTextField search = new JTextField() {
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getDocument().getLength() > 0 || hasFocus()) return;
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            g.setFont(getFont());
            g.setColor(Theme.MUTED);
            FontMetrics metrics = g.getFontMetrics();
            int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g.drawString("Cari nama item...", 2, y);
            g.dispose();
        }
    };

    private final List<Theme.Btn> tabs = new ArrayList<>();

    private final JLabel countLabel = Theme.label(
            "0 ITEM",
            Theme.SMALL,
            Theme.MUTED
    );

    private String cat = "Semua";

    public ItemBrowser(Supplier<List<Entry>> source) {
        super(new BorderLayout(0, 16));

        this.source = source;
        setOpaque(false);

        add(createHeader(), BorderLayout.NORTH);
        scroll = createContent();
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { adaptGridColumns(); }
        });
        SmoothScroll.apply(scroll);
        contentTransition.add(scroll, BorderLayout.CENTER);
        add(contentTransition, BorderLayout.CENTER);

        refresh();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(
                new BorderLayout(0, 12)
        );

        header.setOpaque(false);

        JPanel titleArea = new JPanel(
                new BorderLayout()
        );

        titleArea.setOpaque(false);

        JLabel title = Theme.label(
                "KOLEKSI ITEM",
                Theme.H2,
                Theme.TEXT
        );

        JLabel subtitle = Theme.label(
                "Kelola dan temukan item petualanganmu.",
                Theme.SMALL,
                Theme.MUTED
        );

        JPanel titleText = new JPanel();
        titleText.setOpaque(false);
        titleText.setLayout(
                new BoxLayout(titleText, BoxLayout.Y_AXIS)
        );

        titleText.add(title);
        titleText.add(Box.createVerticalStrut(4));
        titleText.add(subtitle);

        titleArea.add(titleText, BorderLayout.WEST);
        titleArea.add(countLabel, BorderLayout.EAST);

        JPanel controls = new JPanel(new BorderLayout(0, 8));
        controls.setOpaque(false);

        JPanel tabRow = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 7, 0)
        );

        tabRow.setOpaque(false);
        tabRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (String category : CATS) {
            Theme.Btn button = new Theme.Btn(
                    category,
                    Theme.PANEL2
            );

            button.setFont(Theme.sans(Font.BOLD, 14));
            button.setBorder(
                    new EmptyBorder(8, 14, 8, 14)
            );

            button.addActionListener(e -> {
                if (category.equals(cat)) {
                    return;
                }
                contentTransition.captureBeforeSwitch();
                cat = category;
                renderItems(true);
            });

            tabs.add(button);
            tabRow.add(button);
        }

        search.setFont(Theme.BODY);
        search.setForeground(Theme.TEXT);
        search.setCaretColor(Theme.GOLD);
        search.setOpaque(false);
        search.setBorder(new EmptyBorder(0, 0, 0, 0));
        search.setToolTipText("Cari nama item");

        search.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {

                    @Override
                    public void insertUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        renderItems(false);
                    }

                    @Override
                    public void removeUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        renderItems(false);
                    }

                    @Override
                    public void changedUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        renderItems(false);
                    }
                }
        );

        JPanel searchShell = new JPanel(new BorderLayout(10, 0));
        searchShell.setOpaque(true);
        searchShell.setBackground(Theme.PANEL2);
        searchShell.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                new EmptyBorder(0, 12, 0, 12)
        ));
        searchShell.setPreferredSize(new Dimension(272, 42));
        searchShell.setMinimumSize(new Dimension(190, 42));
        searchShell.setMaximumSize(new Dimension(272, 42));
        searchShell.add(new JLabel(new SearchGlyph()), BorderLayout.WEST);
        searchShell.add(search, BorderLayout.CENTER);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        searchRow.setOpaque(false);
        searchRow.add(searchShell);

        controls.add(tabRow, BorderLayout.NORTH);
        controls.add(searchRow, BorderLayout.SOUTH);

        boolean[] sideBySideControls = {false};
        header.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                boolean wide = header.getWidth() >= 980;
                if (wide != sideBySideControls[0]) {
                    controls.removeAll();
                    controls.setLayout(wide
                            ? new BorderLayout(14, 0)
                            : new BorderLayout(0, 8));
                    if (wide) {
                        controls.add(tabRow, BorderLayout.WEST);
                        controls.add(searchShell, BorderLayout.EAST);
                    } else {
                        controls.add(tabRow, BorderLayout.NORTH);
                        controls.add(searchRow, BorderLayout.SOUTH);
                    }
                    sideBySideControls[0] = wide;
                    controls.revalidate();
                }

                boolean wrapTabs = header.getWidth() < 610;
                LayoutManager layout = wrapTabs
                        ? new GridLayout(2, 3, 7, 6)
                        : new FlowLayout(FlowLayout.LEFT, 7, 0);
                if (!layout.getClass().equals(tabRow.getLayout().getClass())) {
                    tabRow.setLayout(layout);
                    tabRow.revalidate();
                    header.revalidate();
                }
            }
        });

        header.add(titleArea, BorderLayout.NORTH);
        header.add(controls, BorderLayout.CENTER);

        return header;
    }

    private JScrollPane createContent() {
        grid.setOpaque(false);

        JPanel content = new Theme.ScrollBody(
                new BorderLayout()
        );

        content.setBorder(
                new EmptyBorder(2, 2, 12, 2)
        );

        content.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = Theme.scroll(content);

        scroll.setBorder(null);

        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.getVerticalScrollBar().setUnitIncrement(18);

        return scroll;
    }

    private void adaptGridColumns() {
        if (scroll == null) return;
        int width = scroll.getViewport().getWidth();
        int columns = width >= 940 ? 3 : width >= 660 ? 2 : 1;
        if (columns == gridColumns) return;
        gridColumns = columns;
        grid.setLayout(new GridLayout(0, gridColumns, 14, 14));
        grid.revalidate();
        grid.repaint();
    }

    @Override
    public void refresh() {
        renderItems(false);
    }

    private void renderItems(boolean animate) {
        updateTabs();

        String keyword = search.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        grid.removeAll();

        int shown = 0;

        List<Entry> entries = source.get();

        if (entries != null) {
            for (Entry entry : entries) {
                if (entry == null) {
                    continue;
                }

                if (!matchesCategory(entry)) {
                    continue;
                }

                if (!matchesSearch(entry, keyword)) {
                    continue;
                }

                grid.add(createCard(entry));
                shown++;
            }
        }

        countLabel.setText(shown + " ITEM");

        if (shown == 0) {
            grid.add(createEmptyState());
        }

        grid.revalidate();
        grid.repaint();
        SwingUtilities.invokeLater(() -> {
            scroll.getViewport().setViewPosition(new Point(0, 0));
            if (animate) {
                contentTransition.playTransition();
            }
        });
    }

    private void updateTabs() {
        for (int i = 0; i < tabs.size(); i++) {
            boolean selected = CATS[i].equals(cat);

            tabs.get(i).setBase(
                    selected
                            ? Theme.GOLD_DARK
                            : Theme.PANEL2
            );

            tabs.get(i).setForeground(
                    selected
                            ? Theme.GOLD
                            : Theme.TEXT
            );
        }
    }

    private boolean matchesCategory(Entry entry) {
        if ("Semua".equalsIgnoreCase(cat)) {
            return true;
        }
        String entryCat = safe(entry.category()).trim();
        return cat.equalsIgnoreCase(entryCat);
    }

    private boolean matchesSearch(
            Entry entry,
            String keyword
    ) {
        if (keyword.isEmpty()) {
            return true;
        }

        String name = safe(entry.name())
                .toLowerCase(Locale.ROOT);

        String info = safe(entry.info())
                .toLowerCase(Locale.ROOT);

        return name.contains(keyword)
                || info.contains(keyword);
    }

    private JPanel createCard(Entry entry) {
        Color accent = entry.color() != null
                ? entry.color()
                : Theme.GOLD;

        Theme.Card card = new Theme.Card(
                new BorderLayout(22, 12),
                Theme.PANEL2,
                15
        );

        card.setPreferredSize(
                new Dimension(280, 200)
        );

        JPanel header = new JPanel(
                new BorderLayout(8, 0)
        );

        header.setOpaque(false);

        JLabel name = Theme.label(
                safe(entry.name()),
                Theme.serif(Font.BOLD, 17),
                accent
        );

        header.add(name, BorderLayout.CENTER);

        if (!safe(entry.badge()).isEmpty()) {
            Theme.Pill badge = new Theme.Pill(
                    entry.badge(),
                    Theme.GOLD
            );

            header.add(badge, BorderLayout.EAST);
        }

        JTextArea description = new JTextArea(
                safe(entry.info())
        );

        description.setEditable(false);
        description.setFocusable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setOpaque(false);
        description.setBorder(null);
        description.setMargin(new Insets(2, 0, 0, 0));
        description.setFont(Theme.SMALL);
        description.setForeground(Theme.MUTED);
        description.setRows(3);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setBorder(new EmptyBorder(2, 0, 0, 2));

        details.setLayout(
                new BoxLayout(details, BoxLayout.Y_AXIS)
        );

        details.add(header);
        details.add(Box.createVerticalStrut(9));
        details.add(description);

        // Ikon punya bidang tetap agar sprite tidak tampak melayang di kartu.
        Theme.Card imageFrame = new Theme.Card(new BorderLayout(), Theme.PANEL, 5);
        imageFrame.setPreferredSize(new Dimension(82, 82));
        imageFrame.setMinimumSize(new Dimension(82, 82));
        JLabel itemImage = new JLabel(ItemImage.icon(entry.name(), 68), SwingConstants.CENTER);
        itemImage.setOpaque(false);
        imageFrame.add(itemImage, BorderLayout.CENTER);

        JPanel footer = new JPanel(
                new BorderLayout(8, 0)
        );

        footer.setOpaque(false);

        JLabel price = Theme.label(
                safe(entry.price()),
                Theme.BOLD,
                Theme.GOLD
        );

        footer.add(price, BorderLayout.WEST);

        if (!safe(entry.button()).isEmpty()) {
            Theme.Btn actionButton = new Theme.Btn(
                    entry.button(),
                    new Color(0x343B4E)
            );

            actionButton.setFont(Theme.SMALL);
            actionButton.setBorder(
                    new EmptyBorder(6, 13, 6, 13)
            );

            actionButton.setEnabled(entry.enabled());

            actionButton.addActionListener(e -> {
                if (entry.action() != null) {
                    entry.action().run();
                }
            });

            footer.add(
                    actionButton,
                    BorderLayout.EAST
            );
        }

        card.add(imageFrame, BorderLayout.WEST);
        card.add(details, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private static final class SearchGlyph implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }

        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            g.setColor(Theme.MUTED);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawOval(x + 2, y + 2, 10, 10);
            g.drawLine(x + 11, y + 11, x + 16, y + 16);
            g.dispose();
        }
    }

    private JPanel createEmptyState() {
        Theme.Card empty = new Theme.Card(
                new BorderLayout(0, 8),
                Theme.PANEL,
                24
        );

        JLabel title = Theme.label(
                "ITEM TIDAK DITEMUKAN",
                Theme.BOLD,
                Theme.TEXT
        );

        JLabel subtitle = Theme.label(
                "Coba gunakan kata kunci atau kategori lain.",
                Theme.SMALL,
                Theme.MUTED
        );

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(
                new BoxLayout(text, BoxLayout.Y_AXIS)
        );

        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);

        empty.add(text, BorderLayout.CENTER);

        return empty;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
