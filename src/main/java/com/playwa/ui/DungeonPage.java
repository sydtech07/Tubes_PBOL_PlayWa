package com.playwa.ui;

import com.playwa.dungeon.Dungeon;
import com.playwa.dungeon.DungeonCatalog;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Locale;

class DungeonPage extends JPanel implements Page {

    private static final int REGULAR_MONSTER_ICON_SIZE = 56;
    private static final int BOSS_MONSTER_ICON_SIZE = 78;

    private final MainFrame m;
    private final Theme.Log log;
    private final JLabel mcAvatar = new JLabel();
    private final JLabel mcSummary = Theme.label("", Theme.SMALL, Theme.MUTED);
    private final JPanel list = new JPanel();
    private final JScrollPane dungeonScroll;

    DungeonPage(MainFrame m, Theme.Log log) {
        super(new GridLayout(1, 2, 16, 0));

        this.m = m;
        this.log = log;

        setOpaque(false);

        list.setOpaque(false);
        list.setLayout(
                new BoxLayout(list, BoxLayout.Y_AXIS)
        );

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

        add(dungeonScroll);
        add(log);
    }

    private JPanel mcHeader() {
        Theme.Card bar = new Theme.Card(new BorderLayout(12, 0), Theme.PANEL, 12).stripe(Theme.GOLD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                new EmptyBorder(8, 12, 8, 12)
        ));

        mcAvatar.setIcon(CharacterImage.avatar(44));
        mcAvatar.setPreferredSize(new Dimension(44, 44));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.add(Theme.label("PETUALANG SIAP TEMPUR", Theme.sans(Font.BOLD, 11), Theme.GOLD));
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
            list.add(Box.createVerticalStrut(14));
        }

        list.revalidate();
        list.repaint();
        SwingUtilities.invokeLater(() -> dungeonScroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private JPanel createDungeonCard(
            Dungeon dungeon,
            boolean unlocked
    ) {
        Color accent = unlocked
                ? Theme.GOLD
                : Theme.LINE;

        Theme.Card card = new Theme.Card(
                new BorderLayout(12, 12),
                Theme.PANEL2,
                16
        ).stripe(accent);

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
                Theme.BODY,
                Theme.MUTED,
                2
        );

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

        JLabel boss = Theme.label(
                "BOSS  |  " + dungeon.getBossName(),
                Theme.BOLD,
                Theme.HP
        );

        JTextArea loot = textBlock(
                "Hadiah: " + dungeon.getLootSummary(),
                Theme.SMALL,
                Theme.MUTED,
                2
        );

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(
                new BoxLayout(details, BoxLayout.Y_AXIS)
        );

        details.add(heading);
        details.add(Box.createVerticalStrut(8));
        details.add(description);
        details.add(Box.createVerticalStrut(10));
        details.add(information);
        details.add(Box.createVerticalStrut(10));
        details.add(monstersPanel);
        details.add(Box.createVerticalStrut(10));
        details.add(boss);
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

        enter.addActionListener(e -> m.startDungeon(dungeon, log));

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
        card.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 520)
        );

        return card;
    }

    private JPanel createMonstersShowcase(
            Dungeon dungeon,
            boolean unlocked
    ) {
        Theme.Card showcase = new Theme.Card(
                new BorderLayout(10, 8),
                Theme.PANEL,
                12
        );

        JLabel title = Theme.label(
                "MONSTER & BOSS DUNGEON",
                Theme.SMALL,
                Theme.GOLD
        );

        JPanel regularRow = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 12, 4)
        );
        regularRow.setOpaque(false);

        for (String regularMonster : regularMonstersFor(dungeon)) {
            JLabel badge = new JLabel(
                    regularMonster,
                    MonsterImage.icon(regularMonster, REGULAR_MONSTER_ICON_SIZE),
                    SwingConstants.CENTER
            );
            badge.setHorizontalTextPosition(SwingConstants.CENTER);
            badge.setVerticalTextPosition(SwingConstants.BOTTOM);
            badge.setIconTextGap(5);
            badge.setFont(Theme.SMALL);
            badge.setForeground(unlocked ? Theme.TEXT : Theme.MUTED);
            badge.setBorder(new EmptyBorder(2, 4, 4, 4));
            regularRow.add(badge);
        }

        String bossName = dungeon.getBossName();
        JPanel bossBox = new JPanel();
        bossBox.setOpaque(false);
        bossBox.setLayout(new BoxLayout(bossBox, BoxLayout.Y_AXIS));
        bossBox.setBorder(new EmptyBorder(0, 10, 4, 6));

        JLabel bossTag = new JLabel("BOSS", SwingConstants.CENTER);
        bossTag.setFont(Theme.SMALL);
        bossTag.setForeground(Theme.GOLD);
        bossTag.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel bossIcon = new JLabel(
                bossName,
                MonsterImage.icon(bossName, BOSS_MONSTER_ICON_SIZE),
                SwingConstants.CENTER
        );
        bossIcon.setHorizontalTextPosition(SwingConstants.CENTER);
        bossIcon.setVerticalTextPosition(SwingConstants.BOTTOM);
        bossIcon.setIconTextGap(5);
        bossIcon.setFont(Theme.BOLD);
        bossIcon.setForeground(Theme.GOLD);
        bossIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        bossBox.add(bossTag);
        bossBox.add(Box.createVerticalStrut(2));
        bossBox.add(bossIcon);

        showcase.add(title, BorderLayout.NORTH);
        showcase.add(regularRow, BorderLayout.CENTER);
        showcase.add(bossBox, BorderLayout.EAST);

        return showcase;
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
                Theme.SMALL,
                Theme.MUTED
        );

        JLabel data = Theme.label(
                value,
                Theme.BOLD,
                color
        );

        box.add(heading, BorderLayout.NORTH);
        box.add(data, BorderLayout.CENTER);

        box.setMinimumSize(new Dimension(0, 62));
        box.setPreferredSize(new Dimension(120, 72));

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

        area.setFont(font);
        area.setForeground(color);
        area.setRows(rows);
        area.setColumns(24);

        return area;
    }
}