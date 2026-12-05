package com.playwa.ui;

import com.playwa.model.BattleRecord;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.service.GameService;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Halaman jurnal untuk meninjau kembali hasil dan catatan pertarungan tersimpan. */
final class JournalPage extends JPanel implements Page {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy  |  HH:mm", Locale.forLanguageTag("id-ID"));

    private final Supplier<Player> player;
    private final GameService game;
    private final JLabel mcAvatar = new JLabel();
    private final JPanel records = new JPanel();
    private final JScrollPane scroll;
    private final JLabel count = Theme.label("", Theme.SMALL, Theme.MUTED);

    JournalPage(Supplier<Player> player, GameService game) {
        super(new BorderLayout(0, 12));
        this.player = player;
        this.game = game;
        setOpaque(false);

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        mcAvatar.setIcon(CharacterImage.avatar(38));
        mcAvatar.setPreferredSize(new Dimension(38, 38));
        left.add(mcAvatar);
        left.add(Theme.label("Perburuan dan dungeon tersimpan otomatis.", Theme.SMALL, Theme.MUTED));

        heading.add(left, BorderLayout.WEST);
        heading.add(count, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        records.setOpaque(false);
        records.setLayout(new BoxLayout(records, BoxLayout.Y_AXIS));
        JPanel body = new Theme.ScrollBody(new BorderLayout());
        body.setBorder(new EmptyBorder(2, 2, 12, 2));
        body.add(records, BorderLayout.NORTH);
        scroll = Theme.scroll(body);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    @Override public void refresh() {
        Player p = player.get();
        mcAvatar.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(38), p != null ? p.getEquippedBorder() : null, 38));
        records.removeAll();
        List<BattleRecord> recent = game.recentBattles(p);
        count.setText(recent.size() + " CATATAN TERAKHIR");
        if (recent.isEmpty()) {
            records.add(emptyState());
        } else {
            for (BattleRecord record : recent) {
                records.add(recordCard(record));
                records.add(Box.createVerticalStrut(12));
            }
        }
        records.revalidate();
        records.repaint();
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private Color outcomeColor(BattleRecord record) {
        return switch (record.getOutcome()) {
            case "WON" -> Theme.SUCCESS;
            case "LOST" -> Theme.HP;
            case "RETREATED", "FLED" -> Theme.WARNING;
            default -> Theme.MUTED;
        };
    }

    private String outcomeLabel(BattleRecord record) {
        return switch (record.getOutcome()) {
            case "WON" -> "MENANG";
            case "LOST" -> "KALAH";
            case "RETREATED" -> "MUNDUR";
            case "FLED" -> "KABUR";
            default -> record.getOutcome();
        };
    }

    private JPanel recordCard(BattleRecord record) {
        Color outcomeColor = outcomeColor(record);
        String result = outcomeLabel(record);

        Theme.Card card = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL2, 15).stripe(outcomeColor);
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(Theme.label(record.getLocation(), Theme.serif(Font.BOLD, 18), Theme.TEXT));
        title.add(Box.createVerticalStrut(4));
        title.add(Theme.label(record.getPlayedAt().format(DATE) + "   |   Level " + record.getCharacterLevel(),
                Theme.SMALL, Theme.MUTED));
        top.add(title, BorderLayout.CENTER);
        top.add(new Theme.Pill(result, outcomeColor), BorderLayout.EAST);

        StringBuilder details = new StringBuilder();
        if ("DUNGEON".equals(record.getMode())) {
            details.append("Lantai ").append(record.getFloorsCleared()).append('/').append(record.getFloorCount()).append("   |   ");
        }
        details.append(record.getRoundsPlayed()).append(" ronde   |   Damage ")
                .append(record.getDamageDealt()).append(" diberikan / ").append(record.getDamageTaken()).append(" diterima");
        details.append("   |   +").append(record.getExpReward()).append(" EXP   |   +")
                .append(record.getGoldReward()).append(" gold");
        JTextArea summary = new JTextArea(details.toString() + "\nLoot: " + record.getLootSummary());
        summary.setEditable(false);
        summary.setFocusable(false);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        summary.setOpaque(false);
        summary.setBorder(null);
        summary.setFont(Theme.SMALL);
        summary.setForeground(Theme.MUTED);
        summary.setRows(2);

        Theme.Btn detail = new Theme.Btn("Buka catatan", Theme.GOLD_DARK);
        detail.setIcon(Theme.icon("book", Theme.GOLD, 15));
        detail.setIconTextGap(7);
        detail.setFont(Theme.SMALL);
        detail.addActionListener(e -> showTranscript(record));
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(Theme.label("Critical " + record.getCriticalHits() + "   |   Dodge " + record.getDodges()
                + "   |   Item " + record.getItemsUsed(), Theme.SMALL, Theme.MUTED), BorderLayout.CENTER);
        footer.add(detail, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        card.add(summary, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        card.setPreferredSize(new Dimension(760, 185));
        return card;
    }

    private JPanel emptyState() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 8), Theme.PANEL, 22);
        card.add(Theme.label("Belum ada catatan pertarungan", Theme.serif(Font.BOLD, 20), Theme.TEXT), BorderLayout.NORTH);
        card.add(Theme.label("Selesaikan satu perburuan atau dungeon. Rekapnya akan tersimpan di sini.",
                Theme.BODY, Theme.MUTED), BorderLayout.CENTER);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        return card;
    }

    private void showTranscript(BattleRecord record) {
        String meta = record.getPlayedAt().format(DATE)
                + "   |   Level " + record.getCharacterLevel()
                + "   |   " + record.getRoundsPlayed() + " ronde";

        GameDialog.openTranscript(
                SwingUtilities.getWindowAncestor(this),
                record.getLocation(),
                meta,
                outcomeLabel(record),
                outcomeColor(record),
                record.getCombatLog()
        );
    }
}