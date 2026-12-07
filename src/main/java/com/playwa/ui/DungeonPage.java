package com.playwa.ui;

import com.playwa.dungeon.Dungeon;
import com.playwa.dungeon.DungeonCatalog;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.Locale;

class DungeonPage extends JPanel implements Page {

    private static final int REGULAR_MONSTER_ICON_SIZE = 76;
    private static final int BOSS_MONSTER_ICON_SIZE = 88;

    private final MainFrame m;
    private final JLabel mcAvatar = new JLabel();
    private final JLabel mcSummary = Theme.label("", Theme.SMALL, Theme.MUTED);
    private final JPanel list = new JPanel();
    private final JScrollPane dungeonScroll;

    DungeonPage(MainFrame m) {
        super(new BorderLayout());
        this.m = m;

        setOpaque(false);

        list.setOpaque(false);
        list.setLayout(new GridLayout(0, 2, 14, 14));

        JPanel content = new Theme.ScrollBody(
                new BorderLayout(0, 10)
        );

        content.setBorder(
                new EmptyBorder(2, 2, 12, 2)
        );

        content.add(mcHeader(), BorderLayout.NORTH);
        content.add(list, BorderLayout.CENTER);

        dungeonScroll = Theme.scroll(content);

        dungeonScroll.setBorder(null);
        dungeonScroll.setOpaque(false);
        dungeonScroll.getViewport().setOpaque(false);

        dungeonScroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );

        dungeonScroll.getVerticalScrollBar().setUnitIncrement(18);
        dungeonScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { adaptColumns(); }
        });

        add(dungeonScroll, BorderLayout.CENTER);
    }

    private void adaptColumns() {
        int width = dungeonScroll.getViewport().getWidth();
        int columns = width >= 960 ? 2 : 1;
        GridLayout layout = (GridLayout) list.getLayout();
        if (layout.getColumns() == columns) return;
        list.setLayout(new GridLayout(0, columns, 14, 14));
        list.revalidate();
    }

    private JPanel mcHeader() {
        Theme.Card bar = new Theme.Card(new BorderLayout(12, 0), Theme.PANEL, 12);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                new EmptyBorder(8, 12, 8, 12)
        ));

        mcAvatar.setIcon(CharacterImage.avatar(44));
        mcAvatar.setPreferredSize(new Dimension(44, 44));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.add(Theme.label("PETUALANG SIAP TEMPUR", Theme.sans(Font.BOLD, 12), Theme.GOLD));
        textBox.add(Box.createVerticalStrut(2));
        textBox.add(mcSummary);

        bar.add(mcAvatar, BorderLayout.WEST);
        bar.add(textBox, BorderLayout.CENTER);
        return bar;
    }

    @Override
    public void refresh() {
        Player p = m.player();
        mcAvatar.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(44), p != null ? p.getEquippedBorder() : null, 44));
        mcSummary.setText(p.getName() + "  •  Lv." + p.getLevel()
                + "  •  ATK " + p.getTotalAttack() + " / DEF " + p.getTotalDefense());

        int playerLevel = p.getLevel();

        list.removeAll();

        for (Dungeon dungeon : DungeonCatalog.all()) {
            boolean unlocked =
                    playerLevel >= dungeon.getMinLevel();

            list.add(createDungeonCard(dungeon, unlocked));
        }

        list.revalidate();
        list.repaint();
        SwingUtilities.invokeLater(() -> dungeonScroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private JPanel createDungeonCard(
            Dungeon dungeon,
            boolean unlocked
    ) {
        Theme.Card card = new Theme.Card(
                new BorderLayout(14, 10),
                Theme.PANEL,
                14
        );

        JPanel heading = new JPanel(
                new BorderLayout(8, 0)
        );

        heading.setOpaque(false);

        JLabel name = Theme.label(
                dungeon.getName(),
                Theme.H2,
                unlocked ? Theme.TEXT : Theme.MUTED
        );

        Theme.Pill status = new Theme.Pill(
                unlocked ? "TERBUKA" : "TERKUNCI",
                unlocked ? Theme.STA : Theme.MUTED
        );

        heading.add(name, BorderLayout.CENTER);
        heading.add(status, BorderLayout.EAST);

        JTextArea description = textBlock(
                dungeon.getDescription(),
                Theme.sans(Font.PLAIN, 15),
                Theme.MUTED,
                2
        );
        Theme.Card story = new Theme.Card(new BorderLayout(10, 0), Theme.PANEL2, 10);
        story.add(new JLabel(Theme.icon("compass", Theme.GOLD, 17)), BorderLayout.WEST);
        story.add(description, BorderLayout.CENTER);

        JPanel information = new JPanel(
                new GridLayout(1, 3, 8, 0)
        );

        information.setOpaque(false);

        information.add(infoBlock(
                "LEVEL MINIMUM",
                String.valueOf(dungeon.getMinLevel()),
                Theme.GOLD
        ));

        information.add(infoBlock(
                "JUMLAH LANTAI",
                String.valueOf(dungeon.getFloors()),
                Theme.TEXT
        ));

        information.add(infoBlock(
                "STAMINA",
                String.valueOf(dungeon.getStaminaCost()),
                Theme.STA
        ));

        JPanel monstersPanel = createMonstersShowcase(dungeon, unlocked);

        JTextArea lootSummary = textBlock(
                dungeon.getLootSummary(),
                Theme.sans(Font.PLAIN, 14),
                Theme.MUTED,
                2
        );
        JPanel lootContent = new JPanel();
        lootContent.setOpaque(false);
        lootContent.setLayout(new BoxLayout(lootContent, BoxLayout.Y_AXIS));
        lootContent.add(Theme.label("HADIAH PETUALANG", Theme.sans(Font.BOLD, 12), Theme.GOLD));
        lootContent.add(Box.createVerticalStrut(3));
        lootContent.add(lootSummary);
        Theme.Card loot = new Theme.Card(new BorderLayout(), Theme.PANEL2, 8);
        loot.add(lootContent, BorderLayout.CENTER);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(
                new BoxLayout(details, BoxLayout.Y_AXIS)
        );

        details.add(heading);
        details.add(Box.createVerticalStrut(8));
        details.add(story);
        details.add(Box.createVerticalStrut(8));
        details.add(information);
        details.add(Box.createVerticalStrut(8));
        details.add(monstersPanel);
        details.add(Box.createVerticalStrut(6));
        details.add(loot);

        Theme.Btn enter = new Theme.Btn(
                unlocked ? "Masuk Dungeon" : "Belum Terbuka",
                unlocked ? Theme.RED : Theme.PANEL
        );

        enter.setEnabled(unlocked);
        enter.setPreferredSize(
                new Dimension(155, 42)
        );

        enter.addActionListener(e -> m.startDungeon(dungeon));

        JPanel footer = new JPanel(
                new BorderLayout()
        );

        footer.setOpaque(false);

        JLabel requirement = Theme.label(
                unlocked
                        ? "Dungeon siap dijelajahi"
                        : "Butuh level " + dungeon.getMinLevel(),
                Theme.SMALL,
                Theme.MUTED
        );

        footer.add(requirement, BorderLayout.CENTER);
        footer.add(enter, BorderLayout.EAST);

        card.add(details, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Tinggi kartu mengikuti isinya (sebelumnya dikunci 500px sehingga bagian bawah terpotong).

        return card;
    }

    private JPanel createMonstersShowcase(
            Dungeon dungeon,
            boolean unlocked
    ) {
        Theme.Card showcase = new Theme.Card(
                new BorderLayout(10, 8),
                Theme.PANEL,
                10
        );

        JLabel title = Theme.label(
                "PENGHUNI DUNGEON",
                Theme.sans(Font.BOLD, 13),
                Theme.GOLD
        );

        List<String> regular = regularMonstersFor(dungeon);
        JPanel lineup = new JPanel(new GridLayout(1, regular.size() + 1, 8, 0));
        lineup.setOpaque(false);
        for (String monster : regular) {
            lineup.add(monsterBadge(monster, REGULAR_MONSTER_ICON_SIZE, unlocked, false));
        }
        lineup.add(monsterBadge(dungeon.getBossName(), BOSS_MONSTER_ICON_SIZE, unlocked, true));
        showcase.add(title, BorderLayout.NORTH);
        showcase.add(lineup, BorderLayout.CENTER);

        return showcase;
    }

    private JPanel monsterBadge(String name, int size, boolean unlocked, boolean boss) {
        Theme.Card badge = new Theme.Card(new BorderLayout(0, 3), Theme.PANEL2, 6);
        badge.add(new Theme.Pill(boss ? "BOSS" : "MONSTER", boss ? Theme.GOLD : Theme.MUTED), BorderLayout.NORTH);
        JLabel image = new JLabel(MonsterImage.icon(name, size), SwingConstants.CENTER);
        image.setPreferredSize(new Dimension(104, 72));
        badge.add(image, BorderLayout.CENTER);
        JLabel caption = Theme.label(
                "<html><div style='text-align:center;width:108px'>" + name + "</div></html>",
                Theme.sans(Font.BOLD, 14),
                boss ? Theme.GOLD : unlocked ? Theme.TEXT : Theme.MUTED
        );
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        badge.add(caption, BorderLayout.SOUTH);
        return badge;
    }

    private List<String> regularMonstersFor(Dungeon dungeon) {
        String key = dungeon.getName() == null
                ? ""
                : dungeon.getName().trim().toLowerCase(Locale.ROOT);

        if (key.contains("gua berlumut")) {
            return List.of("Slime", "Goblin");
        }
        if (key.contains("hutan berbisik")) {
            return List.of("Serigala", "Laba-laba");
        }
        if (key.contains("tambang tua")) {
            return List.of("Kerangka", "Orc");
        }
        if (key.contains("sarang naga")) {
            return List.of("Orc", "Kerangka");
        }
        return List.of();
    }

    private JPanel infoBlock(
            String title,
            String value,
            Color color
    ) {
        Theme.Card box = new Theme.Card(
                new BorderLayout(0, 5),
                Theme.PANEL,
                10
        );

        JLabel heading = Theme.label(
                title,
                Theme.sans(Font.BOLD, 12),
                Theme.MUTED
        );

        JLabel data = Theme.label(
                value,
                Theme.sans(Font.BOLD, 18),
                color
        );

        box.add(heading, BorderLayout.NORTH);
        box.add(data, BorderLayout.CENTER);

        box.setMinimumSize(new Dimension(0, 62));
        box.setPreferredSize(new Dimension(120, 68));

        return box;
    }

    private JTextArea textBlock(
            String value,
            Font font,
            Color color,
            int rows
    ) {
        JTextArea area = new JTextArea(value);

        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(null);
        area.setMargin(new Insets(2, 0, 2, 0));

        area.setFont(font);
        area.setForeground(color);
        // Jumlah baris disesuaikan panjang teks (~45 karakter per baris) supaya teks tidak terpotong.
        area.setRows(Math.max(rows, (value == null ? 0 : value.length() + 44) / 45));
        area.setColumns(24);

        return area;
    }
}