package com.playwa.ui;

import com.playwa.activity.ActivityResult;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ringkasan ekspedisi jelajah dalam panggung kecil bergaya Haven. */
final class ExploreResultDialog extends JDialog {
    ExploreResultDialog(Window owner, Player player, ActivityResult result) {
        super(owner, "Play W.A | Ekspedisi", ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        JPanel frame = new JPanel(new BorderLayout(0, 16));
        frame.setBackground(Theme.BG);
        frame.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xB99B59), 2),
                new EmptyBorder(20, 22, 18, 22)
        ));

        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.add(new HavenMark(48), BorderLayout.WEST);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(Theme.label("CATATAN EKSPEDISI", Theme.sans(Font.BOLD, 12), Theme.GOLD));
        title.add(Box.createVerticalStrut(3));
        title.add(Theme.label("Kembali dari jelajah", Theme.serif(Font.BOLD, 29), Theme.TEXT));
        title.add(Box.createVerticalStrut(2));
        title.add(Theme.label(player.getName() + " • Haven Frontier", Theme.SMALL, Theme.MUTED));
        header.add(title, BorderLayout.CENTER);
        header.add(new Theme.Pill("EKSPEDISI SELESAI", Theme.STA), BorderLayout.EAST);

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.add(new ExpeditionScene());
        content.add(resultColumn(player, result));

        Theme.Btn close = new Theme.Btn("Kembali ke Haven", Theme.GOLD_DARK);
        close.setPreferredSize(new Dimension(190, 44));
        close.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(close);

        frame.add(header, BorderLayout.NORTH);
        frame.add(content, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);
        setContentPane(frame);
        setSize(920, 590);
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(owner);
    }

    private JPanel resultColumn(Player player, ActivityResult result) {
        JPanel column = new JPanel(new BorderLayout(0, 12));
        column.setOpaque(false);
        ProfileBorder unlockedBorder = findUnlockedBorder(result);
        List<String> storyLogs = new ArrayList<>(result.getLogs());
        if (unlockedBorder != null) {
            storyLogs.removeIf(line -> line.startsWith("Hadiah Langka! Border Profil Terbuka:"));
        }

        Theme.Card story = new Theme.Card(new BorderLayout(0, 8), Theme.PANEL, 14);
        story.add(Theme.label("JEJAK PERJALANAN", Theme.sans(Font.BOLD, 12), Theme.GOLD), BorderLayout.NORTH);
        JTextArea narrative = new JTextArea(String.join("\n\n", storyLogs));
        narrative.setEditable(false);
        narrative.setFocusable(false);
        narrative.setLineWrap(true);
        narrative.setWrapStyleWord(true);
        narrative.setOpaque(false);
        narrative.setBorder(null);
        narrative.setFont(Theme.BODY);
        narrative.setForeground(Theme.TEXT);
        narrative.setRows(4);
        JScrollPane narrativeScroll = Theme.scroll(narrative);
        narrativeScroll.setOpaque(false);
        narrativeScroll.getViewport().setOpaque(false);
        story.add(narrativeScroll, BorderLayout.CENTER);

        Theme.Card rewards = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL, 14);
        rewards.add(Theme.label("HASIL YANG DIBAWA PULANG", Theme.sans(Font.BOLD, 12), Theme.GOLD), BorderLayout.NORTH);
        JPanel rewardBody = new JPanel(new BorderLayout(0, 10));
        rewardBody.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 3, 8, 0));
        stats.setOpaque(false);
        stats.add(metric("PENGALAMAN", "+" + result.getExp() + " EXP", Theme.EXP));
        stats.add(metric("GOLD", "+" + result.getGold(), Theme.GOLD));
        stats.add(metric("VITALITAS", player.getHp() + " / " + player.getMaxHp(), Theme.HP));
        rewardBody.add(stats, BorderLayout.NORTH);

        JPanel rewardDetails = new JPanel(new BorderLayout(0, 8));
        rewardDetails.setOpaque(false);
        JPanel lootGrid = new JPanel(new GridLayout(0, 1, 8, 8));
        lootGrid.setOpaque(false);
        Map<String, Integer> loot = new LinkedHashMap<>();
        for (Item item : result.getLoot()) loot.merge(item.getName(), 1, Integer::sum);
        if (loot.isEmpty()) {
            lootGrid.add(Theme.label("Belum ada barang yang ditemukan kali ini.", Theme.SMALL, Theme.MUTED));
        } else {
            loot.forEach((name, quantity) -> lootGrid.add(lootTile(name, quantity)));
        }
        if (unlockedBorder != null) rewardDetails.add(borderReward(unlockedBorder), BorderLayout.NORTH);
        rewardDetails.add(lootGrid, BorderLayout.CENTER);
        rewardBody.add(rewardDetails, BorderLayout.CENTER);
        if (result.isLeveledUp()) {
            rewardBody.add(new Theme.Pill("LEVEL UP • SEKARANG LEVEL " + player.getLevel(), Theme.GOLD), BorderLayout.SOUTH);
        }
        rewards.add(rewardBody, BorderLayout.CENTER);

        column.add(story, BorderLayout.NORTH);
        column.add(rewards, BorderLayout.CENTER);
        return column;
    }

    private ProfileBorder findUnlockedBorder(ActivityResult result) {
        String prefix = "Hadiah Langka! Border Profil Terbuka: ";
        for (String line : result.getLogs()) {
            if (!line.startsWith(prefix)) continue;
            String displayName = line.substring(prefix.length()).replaceFirst("!$", "").trim();
            for (ProfileBorder border : ProfileBorder.values()) {
                if (border.getDisplayName().equalsIgnoreCase(displayName)) return border;
            }
        }
        return null;
    }

    private JPanel borderReward(ProfileBorder border) {
        Theme.Card card = new Theme.Card(new BorderLayout(10, 0), new Color(0x282115), 10);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.GOLD),
                new EmptyBorder(8, 10, 8, 10)
        ));
        card.add(new JLabel(border.previewIcon(46)), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.label("BORDER PROFIL TERBUKA", Theme.sans(Font.BOLD, 10), Theme.GOLD));
        text.add(Box.createVerticalStrut(3));
        text.add(Theme.label(border.getDisplayName(), Theme.BOLD, Theme.TEXT));
        text.add(Theme.label("Pasang dari profil petualang", Theme.SMALL, Theme.MUTED));
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel metric(String label, String value, Color accent) {
        Theme.Card box = new Theme.Card(new BorderLayout(0, 5), Theme.PANEL2, 9);
        box.add(Theme.label(label, Theme.sans(Font.BOLD, 9), Theme.MUTED), BorderLayout.NORTH);
        box.add(Theme.label(value, Theme.sans(Font.BOLD, 17), accent), BorderLayout.CENTER);
        return box;
    }

    private JPanel lootTile(String name, int quantity) {
        Theme.Card tile = new Theme.Card(new BorderLayout(8, 0), Theme.PANEL2, 8);
        JLabel icon = new JLabel(ItemImage.icon(name, 46), SwingConstants.CENTER);
        icon.setPreferredSize(new Dimension(48, 48));
        tile.add(icon, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.label(name, Theme.sans(Font.BOLD, 12), Theme.TEXT));
        text.add(Box.createVerticalStrut(3));
        text.add(Theme.label("x" + quantity, Theme.SMALL, Theme.GOLD));
        tile.add(text, BorderLayout.CENTER);
        return tile;
    }

    private static final class ExpeditionScene extends JPanel {
        private final JLabel hero = new JLabel();

        ExpeditionScene() {
            super(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(320, 400));
            JPanel title = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            title.setOpaque(false);
            title.setBorder(new EmptyBorder(14, 14, 0, 14));
            title.add(new Theme.Pill("WILDERNESS • ROUTE 01", Theme.STA));
            CharacterImage.attachAnimated(hero, CharacterImage.Pose.WALK, 205, 260);
            hero.setHorizontalAlignment(SwingConstants.CENTER);
            hero.setVerticalAlignment(SwingConstants.BOTTOM);
            add(title, BorderLayout.NORTH);
            add(hero, BorderLayout.CENTER);
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            int w = getWidth(), h = getHeight();
            Shape rounded = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 22, 22);
            Shape previous = g.getClip();
            g.clip(rounded);
            g.setPaint(new GradientPaint(0, 0, new Color(0x283349), 0, h, new Color(0x111923)));
            g.fillRect(0, 0, w, h);

            g.setColor(new Color(255, 221, 153, 120));
            g.fill(new Ellipse2D.Float(w * 0.68f, h * 0.10f, 46, 46));
            g.setColor(new Color(255, 230, 190, 35));
            g.fill(new Ellipse2D.Float(w * 0.60f, h * 0.05f, 72, 72));

            int horizon = (int) (h * 0.66);
            g.setColor(new Color(0x364157));
            g.fillPolygon(new int[]{0, (int) (w * .18), (int) (w * .38), (int) (w * .57), w},
                    new int[]{horizon + 12, horizon - 60, horizon + 8, horizon - 48, horizon + 14}, 5);
            g.setColor(new Color(0x202C35));
            g.fillRect(0, horizon + 6, w, h - horizon);

            Path2D trail = new Path2D.Double();
            trail.moveTo(w * .28, h);
            trail.curveTo(w * .40, h * .84, w * .70, h * .80, w * .48, h * .68);
            trail.curveTo(w * .40, h * .63, w * .48, h * .60, w * .55, h * .58);
            g.setColor(new Color(0x8B, 0x79, 0x5A, 125));
            g.setStroke(new BasicStroke(26, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(trail);

            drawPine(g, 18, horizon + 8, 82);
            drawPine(g, w - 82, horizon + 12, 92);
            drawPine(g, (int) (w * .12), horizon + 30, 52);
            g.setClip(previous);
            g.setColor(new Color(0x596176));
            g.draw(rounded);
            g.dispose();
        }

        private void drawPine(Graphics2D g, int x, int y, int size) {
            g.setColor(new Color(0x111A20));
            g.fillRect(x + size / 2 - 3, y - size / 4, 6, size / 3);
            g.setColor(new Color(0x19262D));
            for (int i = 0; i < 3; i++) {
                int width = size - i * size / 4;
                int top = y - size + i * size / 4;
                g.fillPolygon(new int[]{x + size / 2, x + (size - width) / 2, x + (size + width) / 2},
                        new int[]{top, top + size / 3, top + size / 3}, 3);
            }
        }
    }
}
