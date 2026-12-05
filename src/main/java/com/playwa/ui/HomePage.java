package com.playwa.ui;

import com.playwa.activity.Adventure;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Beranda: status karakter, equipment, aksi cepat, dan catatan petualangan. */
class HomePage extends JPanel implements Page {
    private static final String REST_DESC = "Pulihkan stamina dan HP";
    private static final Color DEF_BLUE = new Color(0x6EA8FF);

    private final MainFrame m;
    private final Theme.Log log;
    private final JLabel avatar = new JLabel();
    private final JLabel mcCompanion = new JLabel();
    private final JLabel name = Theme.label("", Theme.serif(Font.BOLD, 30), Theme.TEXT);
    private final JLabel attack = stat(), defense = stat(), level = stat(), gold = stat();
    private final JLabel expText = Theme.label("", Theme.SMALL, Theme.MUTED);
    private final JLabel equipCount = Theme.label("", Theme.SMALL, Theme.GOLD);
    private final Theme.Bar exp = new Theme.Bar(Theme.EXP);
    private final JPanel loadout = new JPanel(new GridLayout(2, 2, 12, 12));
    private final Theme.Btn restBtn;

    private boolean restingActive;
    private Timer wakeTimer;

    HomePage(MainFrame m, Theme.Log log) {
        super(new BorderLayout(18, 0));
        this.m = m;
        this.log = log;
        setOpaque(false);
        restBtn = action("Rest", REST_DESC, Theme.BLUE, e -> {
            m.rest(log);
            triggerRestSnore();
        });

        JPanel left = new JPanel(new BorderLayout(0, 16)); left.setOpaque(false);
        left.add(overview(), BorderLayout.NORTH); left.add(equipment(), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(0, 14)); right.setOpaque(false);
        right.setPreferredSize(new Dimension(430, 0));
        right.add(actions(), BorderLayout.NORTH);
        right.add(logWithMc(), BorderLayout.CENTER);

        JScrollPane leftScroll = Theme.scroll(left);
        leftScroll.setBorder(null);
        leftScroll.setOpaque(false);
        leftScroll.getViewport().setOpaque(false);
        leftScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        leftScroll.getVerticalScrollBar().setUnitIncrement(22);

        add(leftScroll, BorderLayout.CENTER); add(right, BorderLayout.EAST);
        SmoothScroll.apply(leftScroll);
    }

    private void triggerRestSnore() {
        restingActive = true;
        CharacterImage.attachAnimated(mcCompanion, CharacterImage.Pose.REST, 106, 144);
        CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.REST);

        if (wakeTimer != null && wakeTimer.isRunning()) {
            wakeTimer.stop();
        }
        wakeTimer = new Timer(4500, ev -> {
            restingActive = false;
            CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.IDLE);
            ((Timer) ev.getSource()).stop();
        });
        wakeTimer.setRepeats(false);
        wakeTimer.start();
    }

    private static JLabel stat() { return Theme.label(" ", Theme.BIG, Theme.TEXT); }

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
        Theme.Card c = new Theme.Card(new BorderLayout(0, 6), Theme.PANEL2, 14).stripe(accent);
        value.setForeground(accent == Theme.GOLD ? Theme.GOLD : Theme.TEXT);
        c.add(Theme.label(title, Theme.SMALL, Theme.MUTED), BorderLayout.NORTH); c.add(value, BorderLayout.CENTER);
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
        c.stripe(col);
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
        Theme.Card card = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL, 14);
        card.setPreferredSize(new Dimension(430, 315));
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label("PAPAN PETUALANGAN", Theme.H2, Theme.TEXT));
        heading.add(Box.createVerticalStrut(3));
        heading.add(Theme.label("Pilih langkah berikutnya.", Theme.SMALL, Theme.MUTED));
        JPanel list = new JPanel(new GridLayout(3, 1, 0, 9)); list.setOpaque(false);
        list.add(action("Jelajah", "Cari material dan kejutan di alam liar", Theme.GREEN, e -> {
            restingActive = false;
            CharacterImage.attachAnimated(mcCompanion, CharacterImage.Pose.WALK, 106, 144);
            CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.WALK);
            m.run(new Adventure(), log);
            Timer walkDone = new Timer(2500, ev -> {
                CharacterImage.setAnimatedPose(mcCompanion, CharacterImage.Pose.IDLE);
                ((Timer) ev.getSource()).stop();
            });
            walkDone.setRepeats(false);
            walkDone.start();
        }));
        list.add(action("Berburu", "Hadapi monster untuk EXP dan loot", Theme.RED, e -> {
            restingActive = false;
            m.startHunt(log);
        }));
        list.add(restBtn);
        card.add(heading, BorderLayout.NORTH); card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel logWithMc() {
        JPanel box = new JPanel(new BorderLayout(10, 0));
        box.setOpaque(false);

        Theme.Card mcCard = new Theme.Card(new BorderLayout(0, 4), Theme.PANEL2, 14).stripe(Theme.GOLD);
        mcCard.setPreferredSize(new Dimension(132, 0));
        JLabel cap = Theme.label("MC", Theme.sans(Font.BOLD, 11), Theme.GOLD);
        cap.setHorizontalAlignment(SwingConstants.CENTER);
        CharacterImage.attachAnimated(
                mcCompanion,
                restingActive ? CharacterImage.Pose.REST : CharacterImage.Pose.IDLE,
                106,
                144
        );
        mcCompanion.setHorizontalAlignment(SwingConstants.CENTER);
        mcCard.add(cap, BorderLayout.NORTH);
        mcCard.add(mcCompanion, BorderLayout.CENTER);

        box.add(mcCard, BorderLayout.WEST);
        box.add(log, BorderLayout.CENTER);
        return box;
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
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setBorder(new EmptyBorder(9, 15, 9, 15));
        b.setPreferredSize(new Dimension(330, 72));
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
        CharacterImage.attachAnimated(
                mcCompanion,
                restingActive ? CharacterImage.Pose.REST : CharacterImage.Pose.IDLE,
                106,
                144
        );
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