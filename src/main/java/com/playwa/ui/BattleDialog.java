package com.playwa.ui;

import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import com.playwa.model.Food;
import com.playwa.model.InventorySlot;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.Potion;
import com.playwa.model.Usable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Interactive turn-by-turn battle window for hunting and dungeon runs. */
final class BattleDialog extends JDialog {
    private static final Logger LOG = LoggerFactory.getLogger(BattleDialog.class);
    private final BattleSession session;
    private final Services services;
    private final Theme.Log adventureLog;
    private final Runnable onClose;
    private final Theme.Bar heroHp = new Theme.Bar(Theme.HP), enemyHp = new Theme.Bar(new Color(0xE78B58));
    private final JLabel heroHpText = Theme.label("", Theme.SMALL, Theme.TEXT);
    private final JLabel enemyHpText = Theme.label("", Theme.SMALL, Theme.TEXT);
    private final JLabel heroTitle = Theme.label("", Theme.sans(Font.BOLD, 12), Theme.HP);
    private final JLabel enemyTitle = Theme.label("", Theme.sans(Font.BOLD, 12), new Color(0xE78B58));
    private final JLabel encounterTitle = Theme.label("", Theme.serif(Font.BOLD, 24), Theme.TEXT);
    private final JLabel roundLabel = Theme.label("", Theme.sans(Font.BOLD, 13), Theme.GOLD);
    private final BattleStage stage = new BattleStage();
    private final JTextPane feed = new JTextPane();
    private final StyledDocument document = feed.getStyledDocument();
    private final Theme.Btn attack = new Theme.Btn("Serang", new Color(0x63333A));
    private final Theme.Btn guard = new Theme.Btn("Bertahan", new Color(0x344151));
    private final Theme.Btn item = new Theme.Btn("Gunakan Item", new Color(0x3A3155));
    private final Theme.Btn retreat = new Theme.Btn("Mundur", new Color(0x2B3038));
    private final Theme.Btn close = new Theme.Btn("Kembali ke Haven", new Color(0x665021));
    private boolean paidOut;

    BattleDialog(Window owner, BattleSession session, Services services, Theme.Log adventureLog, Runnable onClose) {
        super(owner, "Play W.A | Pertarungan", Dialog.ModalityType.APPLICATION_MODAL);
        this.session = session; this.services = services; this.adventureLog = adventureLog; this.onClose = onClose;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        AudioManager.playLoop("/audio/battle.wav");
        setMinimumSize(new Dimension(800, 550));
        setSize(1000, 700);
        setLocationRelativeTo(owner);
        attack.setIcon(Theme.icon("sword", Theme.TEXT, 16));
        guard.setIcon(Theme.icon("shield", Theme.TEXT, 16));
        item.setIcon(Theme.icon("potion", Theme.TEXT, 16));
        attack.setIconTextGap(8);
        guard.setIconTextGap(8);
        item.setIconTextGap(8);
        setContentPane(buildContent());
        attack.addActionListener(e -> { AudioManager.playSfx("/audio/attack.wav"); takeTurn(session::attack); });
        guard.addActionListener(e -> { AudioManager.playSfx("/audio/guard.wav"); takeTurn(session::defend); });
        item.addActionListener(e -> chooseItem());
        retreat.addActionListener(e -> confirmRetreat());
        close.addActionListener(e -> {
            if (session.isComplete() && !paidOut) completeEncounter();
            else leave();
        });
        drainFeed(); refreshHud();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));
        root.add(buildHeader(), BorderLayout.NORTH);
        stage.setPreferredSize(new Dimension(900, 215));
        root.add(stage, BorderLayout.CENTER);

        Theme.Card narrative = new Theme.Card(new BorderLayout(0, 8), Theme.PANEL, 12);
        JPanel caption = new JPanel(new BorderLayout()); caption.setOpaque(false);
        caption.add(Theme.label("CATATAN PERTARUNGAN", Theme.sans(Font.BOLD, 12), Theme.GOLD), BorderLayout.WEST);
        caption.add(new Theme.Divider(), BorderLayout.SOUTH);
        feed.setEditable(false); feed.setFocusable(false); feed.setOpaque(false);
        feed.setFont(Theme.BODY); feed.setForeground(Theme.TEXT); feed.setMargin(new Insets(3, 3, 3, 8));
        narrative.add(caption, BorderLayout.NORTH);
        narrative.add(Theme.scroll(feed), BorderLayout.CENTER);
        narrative.setPreferredSize(new Dimension(900, 155));

        JPanel footer = new JPanel(new BorderLayout(0, 10)); footer.setOpaque(false);
        footer.add(narrative, BorderLayout.CENTER);
        JPanel controls = new JPanel(new GridLayout(1, 4, 10, 0)); controls.setOpaque(false);
        for (Theme.Btn button : new Theme.Btn[]{attack, guard, item, retreat}) {
            button.setPreferredSize(new Dimension(160, 44));
            controls.add(button);
        }
        close.setVisible(false); close.setPreferredSize(new Dimension(210, 44));
        JPanel command = new JPanel(new BorderLayout()); command.setOpaque(false);
        command.add(controls, BorderLayout.CENTER); command.add(close, BorderLayout.EAST);
        footer.add(command, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildHeader() {
        JPanel outer = new JPanel(new BorderLayout(14, 0)); outer.setOpaque(false);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        String title = session.getMode() == BattleSession.Mode.HUNT ? "Perburuan" : session.getDungeon().getName();
        encounterTitle.setText(title);
        heading.add(encounterTitle); heading.add(Box.createVerticalStrut(3)); heading.add(roundLabel);
        outer.add(heading, BorderLayout.WEST);

        JPanel fighters = new JPanel(new GridLayout(1, 3, 12, 0)); fighters.setOpaque(false);
        fighters.add(healthCard(heroTitle, heroHp, heroHpText));
        JLabel versus = Theme.label("VS", Theme.serif(Font.BOLD, 19), Theme.GOLD);
        versus.setHorizontalAlignment(SwingConstants.CENTER); fighters.add(versus);
        fighters.add(healthCard(enemyTitle, enemyHp, enemyHpText));

        outer.add(fighters, BorderLayout.CENTER);

        return outer;

    }

    private Theme.Card healthCard(JLabel title, Theme.Bar bar, JLabel value) {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 5), Theme.PANEL, 10);
        card.add(title, BorderLayout.NORTH);
        bar.setPreferredSize(new Dimension(190, 9));
        JPanel row = new JPanel(new BorderLayout(8, 0)); row.setOpaque(false);
        row.add(bar, BorderLayout.CENTER); row.add(value, BorderLayout.EAST);
        card.add(row, BorderLayout.CENTER);
        return card;
    }

    private void takeTurn(Runnable action) {
        if (session.isComplete()) return;
        setActionsEnabled(false);
        try {
            action.run();
            drainFeed(); refreshHud();
            services.game().saveCombatPlayer(session.getPlayer());
            if (session.isComplete()) completeEncounter(); else setActionsEnabled(true);
        } catch (RuntimeException ex) {
            appendLine("Aksi gagal: " + ex.getMessage());
            if (session.isComplete()) completeEncounter(); else setActionsEnabled(true);
        }
    }

    private void chooseItem() {
        List<InventorySlot> stock = services.inventory().list(session.getPlayer());
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(Theme.PANEL);
        menu.setBorder(BorderFactory.createLineBorder(Theme.GOLD_DARK));
        int choices = 0;
        for (InventorySlot slot : stock) {
            Item candidate = slot.getItem();
            if (!(candidate instanceof Potion) && !(candidate instanceof Food)) continue;
            JMenuItem option = new JMenuItem(candidate.getName() + "  x" + slot.getQuantity()
                    + "  •  " + candidate.getDescription());
            option.setBackground(Theme.PANEL);
            option.setForeground(Theme.TEXT);
            option.setFont(Theme.SMALL);
            option.addActionListener(e -> useItem(candidate)); menu.add(option); choices++;
        }
        if (choices == 0) {
            appendLine("Tasmu tidak berisi potion atau makanan yang bisa dipakai saat bertarung.");
            return;
        }
        menu.show(item, 0, item.getHeight());
    }

    private void useItem(Item selected) {
        Player player = session.getPlayer();
        if (selected instanceof Usable usable && !usable.canUse(player)) {
            appendLine(usable.unavailableMessage(player)); return;
        }
        AudioManager.playSfx("/audio/item.wav");
        takeTurn(() -> {
            String message = services.inventory().useItem(player, selected);
        });
    }

    private void confirmRetreat() {
        String action = session.getMode() == BattleSession.Mode.HUNT ? "kabur dari perburuan" : "mundur dari dungeon";
        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin " + action + "? Status dan stamina saat ini tetap tersimpan.",
                "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        AudioManager.playSfx("/audio/retreat.wav");
        takeTurn(session::retreat);
    }

    private void completeEncounter() {
        if (paidOut) return;
        try {
            ActivityResult result = services.game().finishBattle(session);
            session.markPaidOut();
            paidOut = true;
            List<String> ending = new ArrayList<>(session.getTranscript());
            List<String> summary = new ArrayList<>();
            if (result.getExp() > 0 || result.getGold() > 0 || !result.getLoot().isEmpty()) {
                summary.add("+" + result.getExp() + " EXP  •  +" + result.getGold() + " gold");
                if (result.getLoot().isEmpty()) summary.add("Loot: tidak ada");
                else {
                    Map<String, Integer> counts = new LinkedHashMap<>();
                    result.getLoot().forEach(it -> counts.merge(it.getName(), 1, Integer::sum));
                    counts.forEach((name, count) -> summary.add("Loot: " + name + (count > 1 ? " x" + count : "")));
                }
                if (result.isLeveledUp()) summary.add("LEVEL UP! Sekarang level " + session.getPlayer().getLevel() + ".");
            }
            if (session.getMode() == BattleSession.Mode.DUNGEON)
                summary.add("Lantai ditaklukkan: " + session.getClearedFloors() + "/" + session.getFloorCount());
            summary.add("Rekap: " + session.getRoundsPlayed() + " ronde  •  damage " + session.getDamageDealt()
                    + " diberikan / " + session.getDamageTaken() + " diterima");
            summary.add("Critical " + session.getCriticalHits() + "  •  dodge " + session.getDodges()
                    + "  •  item dipakai " + session.getItemsUsed());
            summary.addAll(result.getLogs());
            String header = encounterTitle.getText() + "  •  " + stateLabel(session.getState());
            adventureLog.add(header, ending);
            if (!summary.isEmpty()) adventureLog.add("HASIL", summary);
            summary.forEach(this::appendLine);
            if (summary.isEmpty()) appendLine("Pertarungan selesai. Tidak ada hadiah yang dibawa pulang.");
        } catch (RuntimeException ex) {
            LOG.error("Gagal menyimpan hasil pertarungan {} untuk player {}.",
                    session.getLocationName(), session.getPlayer().getId(), ex);
            appendLine("Hadiah belum tersimpan. Progres pertarungan masih ada; coba simpan lagi setelah database siap.");
        }
        setActionsEnabled(false);
        close.setVisible(true);
        close.setText(paidOut ? "Kembali ke Haven" : "Coba Simpan Lagi");
        close.requestFocusInWindow();
        roundLabel.setText(stateLabel(session.getState()) + "  •  Pertarungan selesai");
        refreshHud();
    }

    private String stateLabel(BattleSession.State state) {
        return switch (state) {
            case WON -> "MENANG";
            case LOST -> "KALAH";
            case RETREATED -> "MUNDUR";
            case FLED -> "KABUR";
            default -> "BERLANGSUNG";
        };
    }

    private void drainFeed() { session.drainFeed().forEach(this::appendLine); }

    private void appendLine(String text) {
        try {
            int start = document.getLength();
            SimpleAttributeSet style = new SimpleAttributeSet();
            Color color = text.startsWith("CRITICAL") || text.contains("BOSS") ? Theme.GOLD
                    : text.startsWith("DODGE") || text.contains("DITAKLUKKAN") ? Theme.SUCCESS
                    : text.startsWith("STATUS") || text.startsWith("LANTAI") ? Theme.STA
                    : text.contains("tumbang") || text.contains("kehilangan") ? Theme.HP : Theme.TEXT;
            StyleConstants.setForeground(style, color);
            StyleConstants.setFontFamily(style, Theme.SANS);
            StyleConstants.setFontSize(style, 15);
            document.insertString(start, text + "\n", style);
            feed.setCaretPosition(document.getLength());
        } catch (javax.swing.text.BadLocationException ignored) { }
    }

    private void refreshHud() {
        Player player = session.getPlayer();
        heroHp.set(player.getHp(), player.getMaxHp());
        heroHpText.setText(player.getHp() + "/" + player.getMaxHp());
        enemyHp.set(session.getMonster().getHp(), session.getMonsterMaxHp());
        enemyHpText.setText(session.getMonster().getHp() + "/" + session.getMonsterMaxHp());
        String position = session.getMode() == BattleSession.Mode.DUNGEON
                ? "LANTAI " + session.getFloor() + "/" + session.getFloorCount() + "  •  RONDE " + session.getRound()
                : "RONDE " + session.getRound();
        roundLabel.setText(position + "  •  " + (session.isComplete() ? stateLabel(session.getState()) : "GILIRANMU"));
        heroTitle.setText("PETUALANG  •  " + player.getName());
        enemyTitle.setText("MUSUH  •  " + session.getMonster().getName());
        stage.setEncounter(session);
    }

    private void setActionsEnabled(boolean enabled) {
        attack.setEnabled(enabled); guard.setEnabled(enabled); item.setEnabled(enabled); retreat.setEnabled(enabled);
    }

    private void leave() { AudioManager.playLoop("/audio/lobby.wav"); onClose.run(); dispose(); }

    private static final class BattleStage extends JPanel {
        private BattleSession session;
        BattleStage() { setOpaque(false); }
        void setEncounter(BattleSession session) {
            this.session = session;
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (session == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            int width = getWidth(), height = getHeight(), horizon = height * 67 / 100;
            g.setClip(new RoundRectangle2D.Float(0, 0, width, height, 22, 22));
            g.setPaint(new GradientPaint(0, 0, new Color(0x222B3A), 0, height, new Color(0x10141D)));
            g.fillRect(0, 0, width, height);

            int centerX = width / 2;
            g.setColor(new Color(229, 185, 87, 24));
            g.fillOval(centerX - width / 6, -height / 2, width / 3, height * 7 / 5);
            for (int i = 0; i < 18; i++) {
                int x = (i * 137 + 41) % Math.max(1, width);
                int y = (i * 47 + 19) % Math.max(1, horizon - 8);
                g.setColor(new Color(0xC9B98B).darker());
                g.fillOval(x, y, i % 3 == 0 ? 2 : 1, i % 3 == 0 ? 2 : 1);
            }

            Polygon distantRidge = new Polygon(
                    new int[]{0, width * 16 / 100, width * 32 / 100, centerX,
                            width * 68 / 100, width * 84 / 100, width},
                    new int[]{horizon, height * 43 / 100, height * 55 / 100, height * 44 / 100,
                            height * 55 / 100, height * 43 / 100, horizon}, 7);
            g.setColor(new Color(0x293548));
            g.fillPolygon(distantRidge);

            Polygon nearRidge = new Polygon(
                    new int[]{0, width * 15 / 100, width * 34 / 100, centerX,
                            width * 66 / 100, width * 85 / 100, width},
                    new int[]{horizon + 10, height * 56 / 100, height * 63 / 100, height * 57 / 100,
                            height * 63 / 100, height * 56 / 100, horizon + 10}, 7);
            g.setColor(new Color(0x19212C));
            g.fillPolygon(nearRidge);

            g.setPaint(new GradientPaint(0, horizon, new Color(0x26332F), 0, height, new Color(0x11171A)));
            g.fillRect(0, horizon, width, height - horizon);
            g.setColor(new Color(229, 185, 87, 75));
            g.drawLine(0, horizon, width, horizon);

            String enemy = session.getMonster().getName();
            boolean isBoss = session.getMode() == BattleSession.Mode.DUNGEON
                    && session.getFloor() == session.getFloorCount();
            int targetSize = Math.max(96, Math.min(134, height * (isBoss ? 62 : 54) / 100));
            Icon monsterIcon = MonsterImage.icon(enemy, targetSize);
            int iconW = monsterIcon.getIconWidth();
            int iconH = monsterIcon.getIconHeight();
            int iconX = centerX - iconW / 2;
            int groundY = horizon + 2;
            int iconY = Math.max(30, groundY - iconH + 4);

            int shadowW = Math.max(54, iconW * 78 / 100);
            int shadowH = 14;
            g.setColor(new Color(7, 9, 13, 145));
            g.fillOval(centerX - shadowW / 2, groundY - shadowH / 2, shadowW, shadowH);

            int auraW = iconW + 18;
            int auraH = iconH + 12;
            g.setColor(isBoss ? new Color(229, 185, 87, 42) : new Color(229, 185, 87, 22));
            g.fillOval(centerX - auraW / 2, iconY + (iconH - auraH) / 2, auraW, auraH);

            monsterIcon.paintIcon(this, g, iconX, iconY);

            String location = session.getLocationName().toUpperCase(Locale.ROOT);
            g.setFont(Theme.sans(Font.BOLD, 12));
            g.setColor(new Color(0xD4B46D));
            g.drawString(location, 22, 24);
            String progress = session.getMode() == BattleSession.Mode.DUNGEON
                    ? "LANTAI " + session.getFloor() + "/" + session.getFloorCount()
                    : "RONDE " + session.getRound();
            g.setColor(Theme.MUTED);
            g.drawString(progress, width - g.getFontMetrics().stringWidth(progress) - 22, 24);

            String label = isBoss ? "BOSS • " + enemy : enemy;
            g.setFont(Theme.serif(Font.BOLD, 22));
            g.setColor(isBoss ? Theme.GOLD : Theme.TEXT);
            FontMetrics enemyMetrics = g.getFontMetrics();
            g.drawString(label, centerX - enemyMetrics.stringWidth(label) / 2, height - 20);
            g.dispose();
        }
    }
}