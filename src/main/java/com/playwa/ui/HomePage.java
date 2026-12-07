package com.playwa.ui;

import com.playwa.activity.Adventure;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Beranda: status karakter, perlengkapan, aksi cepat, dan panggung outpost. */
class HomePage extends JPanel implements Page {
    private static final String REST_DESC = "Pulihkan stamina dan HP";
    private static final Color DEF_BLUE = new Color(0x6EA8FF);

    private final MainFrame m;
    private final JLabel avatar = new JLabel();
    private final JLabel mcCompanion = new JLabel();
    private final JLabel name = Theme.label("", Theme.serif(Font.BOLD, 30), Theme.TEXT);
    private final JLabel attack = stat(), defense = stat(), level = stat(), gold = stat();
    private final JLabel expText = Theme.label("", Theme.SMALL, Theme.MUTED);
    private final JLabel equipCount = Theme.label("", Theme.SMALL, Theme.GOLD);
    private final Theme.Bar exp = new Theme.Bar(Theme.EXP);
    private final JPanel loadout = new JPanel(new GridLayout(2, 2, 12, 12));
    private final CardLayout responsiveCards = new CardLayout();
    private final JPanel responsiveView = new JPanel(responsiveCards);
    private JPanel leftColumn, rightColumn, compactColumn;
    private JPanel overviewPanel, equipmentPanel, actionsPanel, campPanel;
    private CampBackdrop campScene;
    private JScrollPane compactScroll;
    private boolean compactMode;
    private final Theme.Btn restBtn;

    private boolean restingActive;

    HomePage(MainFrame m) {
        super(new BorderLayout());
        this.m = m;
        setOpaque(false);
        restBtn = action("Rest", REST_DESC, Theme.BLUE, e -> {
            if (m.rest()) triggerRestSnore();
            else {
                restingActive = false;
                CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.IDLE);
            }
        });

        leftColumn = new JPanel(new BorderLayout(0, 16));
        leftColumn.setOpaque(false);
        overviewPanel = overview();
        equipmentPanel = equipment();
        leftColumn.add(overviewPanel, BorderLayout.NORTH);
        leftColumn.add(equipmentPanel, BorderLayout.CENTER);

        rightColumn = new JPanel(new BorderLayout(0, 12));
        rightColumn.setOpaque(false);
        rightColumn.setPreferredSize(new Dimension(410, 0));
        actionsPanel = actions();
        campPanel = campStage();
        rightColumn.add(actionsPanel, BorderLayout.NORTH);
        rightColumn.add(campPanel, BorderLayout.CENTER);

        JPanel wide = new JPanel(new BorderLayout(18, 0));
        wide.setOpaque(false);
        JScrollPane leftScroll = Theme.scroll(leftColumn);
        leftScroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        leftScroll.getHorizontalScrollBar().setUnitIncrement(22);
        styleHorizontalScrollbar(leftScroll.getHorizontalScrollBar());
        leftScroll.setBorder(null);
        leftScroll.setOpaque(false);
        leftScroll.getViewport().setOpaque(false);
        leftScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        leftScroll.getVerticalScrollBar().setUnitIncrement(22);
        wide.add(leftScroll, BorderLayout.CENTER);
        wide.add(rightColumn, BorderLayout.EAST);
        responsiveView.setOpaque(false);
        responsiveView.add(wide, "wide");

        compactColumn = new Theme.ScrollBody(new BorderLayout());
        compactColumn.setLayout(new BoxLayout(compactColumn, BoxLayout.Y_AXIS));
        compactScroll = Theme.scroll(compactColumn);
        compactScroll.setBorder(null);
        compactScroll.setOpaque(false);
        compactScroll.getViewport().setOpaque(false);
        compactScroll.getVerticalScrollBar().setUnitIncrement(22);
        responsiveView.add(compactScroll, "compact");
        add(responsiveView, BorderLayout.CENTER);
        SmoothScroll.apply(leftScroll);
        SmoothScroll.apply(compactScroll);

        setCompactMode(false);
    }

    private static void styleHorizontalScrollbar(JScrollBar bar) {
        bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            private final Color idleThumb = new Color(0x465168);

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return hiddenButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return hiddenButton();
            }

            private JButton hiddenButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                return button;
            }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
                paintCapsule(g, bounds, Theme.LINE);
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
                if (bounds.isEmpty() || !c.isEnabled()) return;

                Color color = isDragging || isThumbRollover() ? Theme.GOLD : idleThumb;
                paintCapsule(g, bounds, color);
            }

            private void paintCapsule(Graphics g, Rectangle bounds, Color color) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(color);

                int height = Math.min(6, bounds.height);
                int y = bounds.y + (bounds.height - height) / 2;
                g2.fillRoundRect(bounds.x, y, bounds.width, height, height, height);
                g2.dispose();
            }
        });

        bar.setOpaque(false);
        bar.setBorder(null);
        bar.setPreferredSize(new Dimension(0, 14));
    }

    private int campSceneHeight() {
        return (campScene != null && campScene.getHeight() > 40) ? campScene.getHeight() : 165;
    }

    private void syncCompanionScale() {
        int availH = campSceneHeight();
        int spriteH = Math.max(96, Math.min(186, availH - 12));
        int spriteW = Math.round(spriteH * 0.75f);
        CharacterImage.attachAnimated(
                mcCompanion,
                restingActive ? CharacterImage.Pose.REST : CharacterImage.Pose.IDLE,
                spriteW,
                spriteH
        );
    }

    private void triggerRestSnore() {
        restingActive = true;
        syncCompanionScale();
        CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.REST);
    }

    private static JLabel stat() { return Theme.label(" ", Theme.BIG, Theme.TEXT); }

    /** Berpindah ke satu kolom saat ruang horizontal tidak cukup untuk dua panel. */
    void adaptToWidth(int width) {
        setCompactMode(width < 1000);
    }

    private void setCompactMode(boolean compact) {
        if (compact == compactMode || compactColumn == null) return;
        if (compact) {
            leftColumn.removeAll();
            rightColumn.removeAll();
            compactColumn.removeAll();
            addCompact(overviewPanel);
            addCompact(equipmentPanel);
            addCompact(actionsPanel);
            addCompact(campPanel);
        } else {
            compactColumn.removeAll();
            leftColumn.add(overviewPanel, BorderLayout.NORTH);
            leftColumn.add(equipmentPanel, BorderLayout.CENTER);
            rightColumn.add(actionsPanel, BorderLayout.NORTH);
            rightColumn.add(campPanel, BorderLayout.CENTER);
        }
        compactMode = compact;
        responsiveCards.show(responsiveView, compact ? "compact" : "wide");
        responsiveView.revalidate();
        responsiveView.repaint();
        SwingUtilities.invokeLater(this::syncCompanionScale);
    }

    private void addCompact(JPanel panel) {
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        compactColumn.add(panel);
        compactColumn.add(Box.createVerticalStrut(14));
    }

    private JPanel overview() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 18), Theme.PANEL, 20);
        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JPanel identity = new JPanel(new BorderLayout(12, 0)); identity.setOpaque(false);

        avatar.setIcon(CharacterImage.avatar(64));
        avatar.setPreferredSize(new Dimension(64, 64));
        identity.add(avatar, BorderLayout.WEST);

        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Theme.label("PETUALANG TERPILIH", Theme.sans(Font.BOLD, 12), Theme.GOLD));
        titles.add(Box.createVerticalStrut(3)); titles.add(name);
        titles.add(Box.createVerticalStrut(3));
        titles.add(Theme.label("Perjalananmu di dunia Haven dimulai dari sini.", Theme.SMALL, Theme.MUTED));
        identity.add(titles, BorderLayout.CENTER);
        Theme.Pill role = new Theme.Pill("ADVENTURER", Theme.GOLD);
        JPanel roleWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4)); roleWrap.setOpaque(false); roleWrap.add(role);
        identity.add(roleWrap, BorderLayout.EAST);
        head.add(identity);

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0)); stats.setOpaque(false);
        stats.add(statCard("SERANGAN", attack, Theme.HP)); stats.add(statCard("PERTAHANAN", defense, DEF_BLUE));
        stats.add(statCard("LEVEL", level, Theme.EXP)); stats.add(statCard("GOLD", gold, Theme.GOLD));

        JPanel xp = new JPanel(new BorderLayout(0, 8)); xp.setOpaque(false);
        JPanel xpHead = new JPanel(new BorderLayout()); xpHead.setOpaque(false);
        xpHead.add(Theme.label("PENGALAMAN", Theme.sans(Font.BOLD, 12), Theme.MUTED), BorderLayout.WEST); xpHead.add(expText, BorderLayout.EAST);
        exp.setPreferredSize(new Dimension(100, 10));
        xp.add(xpHead, BorderLayout.NORTH); xp.add(exp, BorderLayout.CENTER);

        card.add(head, BorderLayout.NORTH); card.add(stats, BorderLayout.CENTER); card.add(xp, BorderLayout.SOUTH);
        return card;
    }

    private Theme.Card statCard(String title, JLabel value, Color accent) {
        Theme.Card c = new Theme.Card(new BorderLayout(0, 7), Theme.PANEL2, 12);
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badge.setOpaque(false);
        badge.add(new Theme.Pill(title, accent));
        value.setForeground(accent);
        value.setHorizontalAlignment(SwingConstants.CENTER);
        c.add(badge, BorderLayout.NORTH);
        c.add(value, BorderLayout.CENTER);
        return c;
    }

    private JPanel equipment() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 14), Theme.PANEL, 18);
        JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label("PERLENGKAPAN PETUALANG", Theme.H2, Theme.TEXT));
        heading.add(Box.createVerticalStrut(3));
        heading.add(Theme.label("Senjata dan armor yang sedang digunakan.", Theme.SMALL, Theme.MUTED));
        head.add(heading, BorderLayout.WEST); head.add(equipCount, BorderLayout.EAST);
        loadout.setOpaque(false);
        card.add(head, BorderLayout.NORTH); card.add(loadout, BorderLayout.CENTER);
        return card;
    }

    private JPanel itemIconBadge(String itemName, Color accent) {
        Theme.Card badge = new Theme.Card(new BorderLayout(), Theme.PANEL, 10);
        badge.setPreferredSize(new Dimension(48, 48));
        badge.setMinimumSize(new Dimension(48, 48));
        badge.setMaximumSize(new Dimension(48, 48));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent.darker(), 1),
                new EmptyBorder(4, 4, 4, 4)
        ));
        JLabel iconLabel = new JLabel(ItemImage.icon(itemName, 36), SwingConstants.CENTER);
        iconLabel.setOpaque(false);
        badge.add(iconLabel, BorderLayout.CENTER);
        return badge;
    }

    private Theme.Card slot(String key, String label, String itemName) {
        Theme.Card c = new Theme.Card(new BorderLayout(0, 6), Theme.PANEL2, 12);
        c.setPreferredSize(new Dimension(215, 142));
        JLabel cap = new JLabel(label.toUpperCase(), Theme.icon(key, Theme.MUTED, 15), SwingConstants.LEFT);
        cap.setFont(Theme.SMALL);
        cap.setForeground(Theme.MUTED);
        if (itemName == null) {
            c.dashed();
            JPanel mid = new JPanel(); mid.setOpaque(false); mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
            mid.add(Theme.label("Slot kosong", Theme.serif(Font.ITALIC, 15), Theme.MUTED)); mid.add(Box.createVerticalStrut(3));
            mid.add(Theme.label("Pilih dari Inventory", Theme.SMALL, new Color(0x5F6676)));
            c.add(cap, BorderLayout.NORTH); c.add(mid, BorderLayout.CENTER);
            return c;
        }
        Item it = m.services().items().findByName(itemName).orElse(null);
        Color col = it == null ? Theme.TEXT : Theme.rarity(it.getRarity());
        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(cap, BorderLayout.WEST);
        if (it != null) top.add(Theme.label(it.getRarity().getLabel(), Theme.SMALL, col), BorderLayout.EAST);

        JPanel info = new JPanel(); info.setOpaque(false); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(Theme.label(itemName, Theme.serif(Font.BOLD, 15), col));
        if (it != null) {
            info.add(Box.createVerticalStrut(2));
            JLabel desc = Theme.label("<html><body style='width:140px'>" + it.getDescription() + "</body></html>", Theme.SMALL, Theme.MUTED);
            info.add(desc);
        }

        JPanel mid = new JPanel(new BorderLayout(10, 0));
        mid.setOpaque(false);
        mid.add(itemIconBadge(itemName, col), BorderLayout.WEST);
        mid.add(info, BorderLayout.CENTER);

        Theme.Btn remove = new Theme.Btn("Lepas", Theme.RED); remove.setFont(Theme.SMALL);
        remove.setBorder(new EmptyBorder(4, 12, 4, 12));
        remove.addActionListener(e -> { Player p = m.player(); p.unequip(key); m.services().players().save(p); m.reload(); });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); bottom.setOpaque(false); bottom.add(remove);
        c.add(top, BorderLayout.NORTH); c.add(mid, BorderLayout.CENTER); c.add(bottom, BorderLayout.SOUTH);
        return c;
    }

    private JPanel actions() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 8), Theme.PANEL, 14);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label("PAPAN PETUALANGAN", Theme.H2, Theme.TEXT));
        heading.add(Box.createVerticalStrut(2));
        heading.add(Theme.label("Pilih langkah berikutnya.", Theme.SMALL, Theme.MUTED));
        JPanel list = new JPanel(new GridLayout(3, 1, 0, 7)); list.setOpaque(false);
        list.add(action("Jelajah", "Cari material dan kejutan di alam liar", Theme.GREEN, e -> {
            restingActive = false;
            int spriteH = Math.max(96, Math.min(144, campSceneHeight() - 12));
            int spriteW = Math.round(spriteH * 0.75f);
            CharacterImage.attachAnimated(mcCompanion, CharacterImage.Pose.WALK, spriteW, spriteH);
            CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.WALK);
            m.run(new Adventure());
            Timer walkDone = new Timer(MainFrame.EXPLORE_DURATION_MS, ev -> {
                CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.IDLE);
                ((Timer) ev.getSource()).stop();
            });
            walkDone.setRepeats(false);
            walkDone.start();
        }));
        list.add(action("Berburu", "Hadapi monster untuk EXP dan loot", Theme.RED, e -> {
            restingActive = false;
            m.startHunt();
        }));
        list.add(restBtn);
        card.add(heading, BorderLayout.NORTH); card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel campStage() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 8), Theme.PANEL2, 10);
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(Theme.label("KEMAH HAVEN", Theme.sans(Font.BOLD, 11), Theme.GOLD), BorderLayout.WEST);
        header.add(new Theme.Pill("SAFE OUTPOST", Theme.STA), BorderLayout.EAST);

        mcCompanion.setHorizontalAlignment(SwingConstants.CENTER);
        mcCompanion.setVerticalAlignment(SwingConstants.BOTTOM);

        campScene = new CampBackdrop();
        campScene.add(mcCompanion, BorderLayout.CENTER);
        campScene.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                syncCompanionScale();
            }
        });
        syncCompanionScale();

        card.add(header, BorderLayout.NORTH);
        card.add(campScene, BorderLayout.CENTER);
        return card;
    }

    private static final class CampBackdrop extends JPanel {
        CampBackdrop() {
            super(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(410, 195));
            setMinimumSize(new Dimension(0, 140));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(0x283146), 0, h, new Color(0x15212A)));
            g.fillRoundRect(0, 0, w, h, 15, 15);
            g.setColor(new Color(248, 218, 157, 85));
            g.fill(new Ellipse2D.Double(w * .74, h * .12, 34, 34));
            g.setColor(new Color(248, 218, 157, 26));
            g.fill(new Ellipse2D.Double(w * .69, h * .07, 54, 54));

            int ridge = (int) (h * .66);
            g.setColor(new Color(0x354054));
            g.fillPolygon(new int[]{0, (int) (w * .18), (int) (w * .36), (int) (w * .58), w},
                    new int[]{ridge + 12, ridge - 28, ridge + 10, ridge - 38, ridge + 8}, 5);
            g.setColor(new Color(0x1B292D));
            g.fillRect(0, ridge + 5, w, h - ridge);

            Path2D path = new Path2D.Double();
            path.moveTo(w * .18, h);
            path.curveTo(w * .28, h * .84, w * .73, h * .82, w * .48, h * .68);
            g.setColor(new Color(0x9A, 0x80, 0x60, 110));
            g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(path);

            drawTree(g, 8, ridge + 12, 55);
            drawTree(g, w - 56, ridge + 10, 64);
            drawTree(g, (int) (w * .15), ridge + 24, 38);

            g.setColor(new Color(0xD99451));
            g.fillOval(w - 66, h - 48, 17, 17);
            g.setColor(new Color(0xFFD77E));
            g.fillOval(w - 62, h - 45, 9, 9);
            g.dispose();
        }

        private void drawTree(Graphics2D g, int x, int y, int size) {
            g.setColor(new Color(0x121A1F));
            g.fillRect(x + size / 2 - 2, y - size / 5, 4, size / 4);
            g.setColor(new Color(0x172326));
            for (int layer = 0; layer < 3; layer++) {
                int width = size - layer * size / 4;
                int top = y - size + layer * size / 4;
                g.fillPolygon(new int[]{x + size / 2, x + (size - width) / 2, x + (size + width) / 2},
                        new int[]{top, top + size / 3, top + size / 3}, 3);
            }
        }
    }

    private static String html(String title, String desc) {
        return "<html><b style='font-size:15px'>" + title + "</b><br><span style='font-size:13px;color:#B8C0CC'>" + desc + "</span></html>";
    }

    private Theme.Btn action(String title, String desc, Color color, java.awt.event.ActionListener l) {
        String glyph = switch (title) {
            case "Jelajah" -> "compass";
            case "Berburu" -> "sword";
            default -> "rest";
        };
        Theme.Btn b = new Theme.Btn(html(title, desc), color);
        b.setIcon(Theme.icon(glyph, Theme.GOLD, 19));
        b.setIconTextGap(12);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        b.setPreferredSize(new Dimension(320, 56));
        b.addActionListener(l);
        return b;
    }

    void setResting(boolean on, String info) {
        restingActive = on;
        restBtn.setText(on ? html("Berhenti", info) : html("Rest", REST_DESC));
        CharacterImage.setAnimatedPose(
                mcCompanion,
                on ? CharacterImage.Pose.REST : CharacterImage.Pose.IDLE
        );
    }

    @Override public void refresh() {
        Player p = m.player();
        avatar.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(64), p.getEquippedBorder(), 64));
        restingActive = m.isResting();
        syncCompanionScale();
        name.setText(p.getName()); attack.setText("" + p.getTotalAttack()); defense.setText("" + p.getTotalDefense());
        level.setText("" + p.getLevel()); gold.setText("" + p.getGold());
        expText.setText(p.getExp() + " / " + p.expToNextLevel()); exp.set(p.getExp(), p.expToNextLevel());
        String[] names = {p.getWeaponName(), p.getHelmetName(), p.getChestName(), p.getBootsName()};
        String[] keys = {"weapon", "helmet", "chest", "boots"}, labels = {"Senjata", "Helm", "Zirah", "Sepatu"};
        loadout.removeAll(); int worn = 0;
        for (int i = 0; i < 4; i++) {
            loadout.add(slot(keys[i], labels[i], names[i]));
            if (names[i] != null) worn++;
        }
        equipCount.setText(worn + " / 4 TERPASANG");
        loadout.revalidate(); loadout.repaint();
    }
}