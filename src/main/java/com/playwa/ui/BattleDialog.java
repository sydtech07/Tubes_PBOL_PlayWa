package com.playwa.ui;

import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import com.playwa.model.Food;
import com.playwa.model.InventorySlot;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.Potion;
import com.playwa.model.ProfileBorder;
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
    private EncounterSummary lastSummary;

    private record EncounterSummary(
            String encounterName,
            BattleSession.State state,
            int exp,
            int gold,
            boolean leveledUp,
            int newLevel,
            Map<String, Integer> lootCounts,
            ProfileBorder unlockedBorder,
            String borderProgressText,
            ProfileBorder nextTargetBorder,
            int clearedFloors,
            int floorCount,
            boolean isDungeon,
            int roundsPlayed,
            int damageDealt,
            int damageTaken,
            int criticalHits,
            int dodges,
            int itemsUsed,
            List<String> logs
    ) {}

    BattleDialog(Window owner, BattleSession session, Services services, Runnable onClose) {
        super(owner, "Play W.A | Pertarungan", Dialog.ModalityType.APPLICATION_MODAL);
        this.session = session; this.services = services; this.onClose = onClose;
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
        attack.addActionListener(e -> {
            AudioManager.playSfx("/audio/attack.wav");
            stage.setMcPose(CharacterImage.Pose.ATTACK);
            takeTurn(session::attack, () -> stage.setMcPose(CharacterImage.Pose.IDLE), true);
        });
        guard.addActionListener(e -> {
            AudioManager.playSfx("/audio/guard.wav");
            takeTurn(session::defend, () -> stage.setMcPose(CharacterImage.Pose.IDLE), true);
        });
        item.addActionListener(e -> chooseItem());
        retreat.addActionListener(e -> confirmRetreat());
        close.addActionListener(e -> {
            if (session.isComplete() && !paidOut) {
                completeEncounter();
            } else if (lastSummary != null) {
                showResultPopup(lastSummary);
            } else {
                leave();
            }
        });
        drainFeed(); refreshHud();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));
        root.add(buildHeader(), BorderLayout.NORTH);
        stage.setPreferredSize(new Dimension(900, 225));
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

    private void takeTurn(Runnable action, Runnable afterReset, boolean allowEnemyCounter) {
        if (session.isComplete()) return;
        setActionsEnabled(false);
        int hpBefore = session.getPlayer().getHp();
        String monsterBefore = session.getMonster().getName();
        int floorBefore = session.getFloor();
        try {
            action.run();
            drainFeed(); refreshHud();
            services.game().saveCombatPlayer(session.getPlayer());

            boolean tookDamage = session.getPlayer().getHp() < hpBefore;
            boolean sameMonsterStillAlive = session.getMonster().getHp() > 0
                    && session.getFloor() == floorBefore
                    && session.getMonster().getName().equals(monsterBefore);
            boolean shouldAnimateEnemyAttack = allowEnemyCounter && (tookDamage || (!session.isComplete() && sameMonsterStillAlive));

            if (shouldAnimateEnemyAttack) {
                javax.swing.Timer delayEnemyTurn = new javax.swing.Timer(230, ev -> {
                    stage.setMcPose(CharacterImage.Pose.IDLE);
                    stage.triggerMonsterAttack(
                            () -> {
                                if (tookDamage) {
                                    stage.setMcPose(CharacterImage.Pose.HURT);
                                }
                            },
                            () -> {
                                afterReset.run();
                                if (session.isComplete()) {
                                    completeEncounter();
                                } else {
                                    setActionsEnabled(true);
                                }
                            }
                    );
                });
                delayEnemyTurn.setRepeats(false);
                delayEnemyTurn.start();
            } else if (session.isComplete()) {
                completeEncounter();
            } else {
                javax.swing.Timer resetPose = new javax.swing.Timer(280, ev -> {
                    afterReset.run();
                    setActionsEnabled(true);
                });
                resetPose.setRepeats(false);
                resetPose.start();
            }
        } catch (RuntimeException ex) {
            appendLine("Aksi gagal: " + ex.getMessage());
            afterReset.run();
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
        takeTurn(() -> services.inventory().useItem(player, selected), () -> stage.setMcPose(CharacterImage.Pose.IDLE), true);
    }

    private void confirmRetreat() {
        String action = session.getMode() == BattleSession.Mode.HUNT ? "kabur dari perburuan" : "mundur dari dungeon";
        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin " + action + "? Status dan stamina saat ini tetap tersimpan.",
                "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        AudioManager.playSfx("/audio/retreat.wav");
        takeTurn(session::retreat, () -> stage.setMcPose(CharacterImage.Pose.IDLE), false);
    }

    private void completeEncounter() {
        if (paidOut) {
            if (lastSummary != null) {
                showResultPopup(lastSummary);
            }
            return;
        }
        stage.setMcPose(CharacterImage.Pose.IDLE);
        try {
            ActivityResult result = services.game().finishBattle(session);
            session.markPaidOut();
            paidOut = true;
            Map<String, Integer> lootCounts = new LinkedHashMap<>();
            result.getLoot().forEach(it -> lootCounts.merge(it.getName(), 1, Integer::sum));

            ProfileBorder unlockedBorder = null;
            String borderProgressText = null;
            ProfileBorder nextTargetBorder = null;
            List<String> displayLogs = new ArrayList<>();

            for (String rawLog : result.getLogs()) {
                if (rawLog.startsWith("BORDER_UNLOCKED:")) {
                    unlockedBorder = ProfileBorder.fromId(rawLog.substring("BORDER_UNLOCKED:".length()));
                } else if (rawLog.startsWith("BORDER_PROGRESS:")) {
                    String[] parts = rawLog.split(":");
                    if (parts.length >= 3) {
                        borderProgressText = parts[1];
                        nextTargetBorder = ProfileBorder.fromId(parts[2]);
                    }
                } else {
                    displayLogs.add(rawLog);
                }
            }

            List<String> summary = new ArrayList<>();
            if (result.getExp() > 0 || result.getGold() > 0 || !result.getLoot().isEmpty() || unlockedBorder != null) {
                summary.add("+" + result.getExp() + " EXP  •  +" + result.getGold() + " gold");
                if (unlockedBorder != null) {
                    summary.add("Hadiah Border Baru: " + unlockedBorder.getDisplayName());
                }
                if (result.getLoot().isEmpty()) summary.add("Loot: tidak ada");
                else {
                    lootCounts.forEach((name, count) -> summary.add("Loot: " + name + (count > 1 ? " x" + count : "")));
                }
                if (result.isLeveledUp()) summary.add("LEVEL UP! Sekarang level " + session.getPlayer().getLevel() + ".");
            }
            if (session.getMode() == BattleSession.Mode.DUNGEON)
                summary.add("Lantai ditaklukkan: " + session.getClearedFloors() + "/" + session.getFloorCount());
            summary.add("Rekap: " + session.getRoundsPlayed() + " ronde  •  damage " + session.getDamageDealt()
                    + " diberikan / " + session.getDamageTaken() + " diterima");
            summary.add("Critical " + session.getCriticalHits() + "  •  dodge " + session.getDodges()
                    + "  •  item dipakai " + session.getItemsUsed());
            summary.addAll(displayLogs);
<<<<<<< HEAD

            String header = encounterTitle.getText() + "  •  " + stateLabel(session.getState());
            adventureLog.add(header, ending);
            if (!summary.isEmpty()) adventureLog.add("HASIL", summary);
=======
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
            summary.forEach(this::appendLine);
            if (summary.isEmpty()) appendLine("Pertarungan selesai. Tidak ada hadiah yang dibawa pulang.");

            lastSummary = new EncounterSummary(
                    encounterTitle.getText(),
                    session.getState(),
                    result.getExp(),
                    result.getGold(),
                    result.isLeveledUp(),
                    session.getPlayer().getLevel(),
                    lootCounts,
                    unlockedBorder,
                    borderProgressText,
                    nextTargetBorder,
                    session.getClearedFloors(),
                    session.getFloorCount(),
                    session.getMode() == BattleSession.Mode.DUNGEON,
                    session.getRoundsPlayed(),
                    session.getDamageDealt(),
                    session.getDamageTaken(),
                    session.getCriticalHits(),
                    session.getDodges(),
                    session.getItemsUsed(),
                    displayLogs
            );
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

        if (lastSummary != null) {
            SwingUtilities.invokeLater(() -> showResultPopup(lastSummary));
        }
    }

    private void showResultPopup(EncounterSummary data) {
        if (!isDisplayable()) return;
        Color accent = switch (data.state()) {
            case WON -> Theme.GOLD;
            case LOST -> Theme.HP;
            case RETREATED, FLED -> Theme.STA;
            default -> Theme.TEXT;
        };
        String headline = switch (data.state()) {
            case WON -> data.isDungeon() ? "DUNGEON DITAKLUKKAN" : "PERBURUAN BERHASIL";
            case LOST -> "PETUALANG TUMBANG";
            case RETREATED -> "MUNDUR DARI DUNGEON";
            case FLED -> "KABUR DARI PERBURUAN";
            default -> "PERTARUNGAN SELESAI";
        };

        int popW = Math.max(760, (int) Math.round(getWidth() * 0.92));
        int popH = Math.max(520, (int) Math.round(getHeight() * 0.90));

        JDialog popup = new JDialog(this, "Play W.A | " + headline, Dialog.ModalityType.APPLICATION_MODAL);
        popup.setUndecorated(true);
        popup.setSize(popW, popH);
        popup.setLocationRelativeTo(this);

        JPanel outer = new JPanel(new BorderLayout(0, 16));
        outer.setBackground(new Color(0x11151E));
        outer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 2),
                new EmptyBorder(24, 28, 24, 28)
        ));

        // Header banner hampir penuh
        JPanel topBanner = new JPanel(new BorderLayout(16, 0));
        topBanner.setOpaque(false);

        JPanel titleCol = new JPanel();
        titleCol.setOpaque(false);
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));

        JLabel tag = Theme.label(
                (data.isDungeon() ? "HASIL DUNGEON  •  " : "HASIL PERBURUAN  •  ") + data.encounterName().toUpperCase(Locale.ROOT),
                Theme.sans(Font.BOLD, 12),
                accent
        );
        JLabel bigTitle = Theme.label(headline, Theme.serif(Font.BOLD, 34), Theme.TEXT);
        JLabel subTitle = Theme.label(
                data.isDungeon()
                        ? "Lantai ditaklukkan: " + data.clearedFloors() + " / " + data.floorCount()
                        + "  •  Total " + data.roundsPlayed() + " ronde"
                        : "Target diburu di " + data.encounterName() + "  •  Total " + data.roundsPlayed() + " ronde",
                Theme.BODY,
                Theme.MUTED
        );

        titleCol.add(tag);
        titleCol.add(Box.createVerticalStrut(4));
        titleCol.add(bigTitle);
        titleCol.add(Box.createVerticalStrut(4));
        titleCol.add(subTitle);

        Theme.Pill badge = new Theme.Pill(stateLabel(data.state()), accent);
        JPanel brandedTitle = new JPanel(new BorderLayout(12, 0));
        brandedTitle.setOpaque(false);
        brandedTitle.add(new HavenMark(48), BorderLayout.WEST);
        brandedTitle.add(titleCol, BorderLayout.CENTER);
        topBanner.add(brandedTitle, BorderLayout.CENTER);
        topBanner.add(badge, BorderLayout.EAST);

        // Konten utama: Kiri (Hadiah & Loot), Kanan (Statistik & Catatan)
        JPanel middle = new JPanel(new GridLayout(1, 2, 18, 0));
        middle.setOpaque(false);

        Theme.Card rewardCard = new Theme.Card(new BorderLayout(0, 12), Theme.PANEL, 14);
        rewardCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        rewardCard.add(Theme.label("HADIAH & LOOT", Theme.sans(Font.BOLD, 13), Theme.GOLD), BorderLayout.NORTH);

        JPanel rewardBody = new JPanel();
        rewardBody.setOpaque(false);
        rewardBody.setLayout(new BoxLayout(rewardBody, BoxLayout.Y_AXIS));

        JPanel currencyRow = new JPanel(new GridLayout(1, 2, 12, 0));
        currencyRow.setOpaque(false);
        currencyRow.add(rewardStatBox("EXP DIPEROLEH", "+" + data.exp() + " EXP", Theme.EXP));
        currencyRow.add(rewardStatBox("GOLD DIPEROLEH", "+" + data.gold() + " GOLD", Theme.GOLD));
        currencyRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        currencyRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        rewardBody.add(currencyRow);

        if (data.leveledUp()) {
            rewardBody.add(Box.createVerticalStrut(10));
            JLabel lvlUp = Theme.label("★ LEVEL UP! SEKARANG LEVEL " + data.newLevel() + " ★", Theme.BOLD, Theme.GOLD);
            lvlUp.setAlignmentX(Component.LEFT_ALIGNMENT);
            rewardBody.add(lvlUp);
        }

        // Kotak khusus Hadiah Border Baru atau Progres 3x Kemenangan Dungeon
        if (data.unlockedBorder() != null) {
            rewardBody.add(Box.createVerticalStrut(12));
<<<<<<< HEAD
            Theme.Card borderBanner = new Theme.Card(new BorderLayout(12, 0), new Color(0x282115), 12).stripe(Theme.GOLD);
=======
            Theme.Card borderBanner = new Theme.Card(new BorderLayout(12, 0), new Color(0x282115), 12);
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
            borderBanner.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.GOLD, 1),
                    new EmptyBorder(10, 12, 10, 12)
            ));
            JLabel borderIcon = new JLabel(data.unlockedBorder().previewIcon(48));
            JPanel borderTextCol = new JPanel();
            borderTextCol.setOpaque(false);
            borderTextCol.setLayout(new BoxLayout(borderTextCol, BoxLayout.Y_AXIS));
            borderTextCol.add(Theme.label("★ BORDER PROFIL BARU TERBUKA! ★", Theme.sans(Font.BOLD, 11), Theme.GOLD));
            borderTextCol.add(Box.createVerticalStrut(2));
            borderTextCol.add(Theme.label("Border " + data.unlockedBorder().getDisplayName(), Theme.BOLD, Theme.TEXT));
            borderTextCol.add(Box.createVerticalStrut(2));
<<<<<<< HEAD
            borderTextCol.add(Theme.label("Dapat dipasang di menu Pengaturan Akun", Theme.SMALL, Theme.MUTED));
=======
            borderTextCol.add(Theme.label("Dapat dipasang dari profil petualang", Theme.SMALL, Theme.MUTED));
>>>>>>> 66da6d1 (ngantuk 2.0 :v)

            borderBanner.add(borderIcon, BorderLayout.WEST);
            borderBanner.add(borderTextCol, BorderLayout.CENTER);
            borderBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
            borderBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
            rewardBody.add(borderBanner);
        } else if (data.isDungeon() && data.state() == BattleSession.State.WON && data.borderProgressText() != null) {
            rewardBody.add(Box.createVerticalStrut(12));
<<<<<<< HEAD
            Theme.Card progressBanner = new Theme.Card(new BorderLayout(12, 0), Theme.PANEL2, 12).stripe(Theme.STA);
=======
            Theme.Card progressBanner = new Theme.Card(new BorderLayout(12, 0), Theme.PANEL2, 12);
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
            progressBanner.setBorder(new EmptyBorder(8, 12, 8, 12));
            if (data.nextTargetBorder() != null) {
                progressBanner.add(new JLabel(data.nextTargetBorder().previewIcon(40)), BorderLayout.WEST);
            }
            JPanel progCol = new JPanel();
            progCol.setOpaque(false);
            progCol.setLayout(new BoxLayout(progCol, BoxLayout.Y_AXIS));
            progCol.add(Theme.label("PROGRES HADIAH BORDER DUNGEON (" + data.borderProgressText() + " MENANG)", Theme.sans(Font.BOLD, 11), Theme.STA));
            progCol.add(Box.createVerticalStrut(2));
            String nextName = data.nextTargetBorder() != null ? data.nextTargetBorder().getDisplayName() : "Border Dungeon";
            progCol.add(Theme.label("Menang 3x dungeon untuk membuka Border " + nextName, Theme.SMALL, Theme.MUTED));
            progressBanner.add(progCol, BorderLayout.CENTER);
            progressBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
            progressBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            rewardBody.add(progressBanner);
        }

        rewardBody.add(Box.createVerticalStrut(14));
        rewardBody.add(Theme.label("ITEM DIDAPATKAN", Theme.sans(Font.BOLD, 12), Theme.MUTED));
        rewardBody.add(Box.createVerticalStrut(8));

        JPanel lootList = new JPanel();
        lootList.setOpaque(false);
        lootList.setLayout(new BoxLayout(lootList, BoxLayout.Y_AXIS));
        if (data.lootCounts().isEmpty()) {
            lootList.add(Theme.label("Tidak ada item loot yang diperoleh.", Theme.BODY, Theme.MUTED));
        } else {
            for (Map.Entry<String, Integer> entry : data.lootCounts().entrySet()) {
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
                row.setOpaque(false);
                JLabel iconLbl = new JLabel(ItemImage.icon(entry.getKey(), 36));
                JLabel textLbl = Theme.label(
                        entry.getKey() + (entry.getValue() > 1 ? "  x" + entry.getValue() : "  x1"),
                        Theme.BOLD,
                        Theme.TEXT
                );
                row.add(iconLbl);
                row.add(textLbl);
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                lootList.add(row);
            }
        }
        JScrollPane lootScroll = Theme.scroll(lootList);
        lootScroll.setBorder(null);
        lootScroll.setOpaque(false);
        lootScroll.getViewport().setOpaque(false);
        rewardBody.add(lootScroll);
        rewardCard.add(rewardBody, BorderLayout.CENTER);

        Theme.Card statsCard = new Theme.Card(new BorderLayout(0, 12), Theme.PANEL, 14);
        statsCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        statsCard.add(Theme.label("STATISTIK & CATATAN", Theme.sans(Font.BOLD, 13), accent), BorderLayout.NORTH);

        JPanel statsBody = new JPanel(new BorderLayout(0, 12));
        statsBody.setOpaque(false);

        JPanel metricsGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        metricsGrid.setOpaque(false);
        metricsGrid.add(rewardStatBox("DAMAGE DIBERIKAN", String.valueOf(data.damageDealt()), Theme.SUCCESS));
        metricsGrid.add(rewardStatBox("DAMAGE DITERIMA", String.valueOf(data.damageTaken()), Theme.HP));
        metricsGrid.add(rewardStatBox("CRITICAL / DODGE", data.criticalHits() + " crit / " + data.dodges() + " dodge", Theme.GOLD));
        metricsGrid.add(rewardStatBox("ITEM DIGUNAKAN", data.itemsUsed() + " item", Theme.STA));
        statsBody.add(metricsGrid, BorderLayout.NORTH);

        JTextArea noteArea = new JTextArea();
        noteArea.setEditable(false);
        noteArea.setFocusable(false);
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setOpaque(false);
        noteArea.setFont(Theme.SMALL);
        noteArea.setForeground(Theme.TEXT);
        if (data.logs().isEmpty()) {
            noteArea.setText("Tidak ada catatan tambahan untuk pertarungan ini.");
        } else {
            noteArea.setText(String.join("\n", data.logs()));
        }
        JScrollPane noteScroll = Theme.scroll(noteArea);
        noteScroll.setBorder(null);
        noteScroll.setOpaque(false);
        noteScroll.getViewport().setOpaque(false);
        statsBody.add(noteScroll, BorderLayout.CENTER);

        statsCard.add(statsBody, BorderLayout.CENTER);

        middle.add(rewardCard);
        middle.add(statsCard);

        // Tombol bawah
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        bottomBar.setOpaque(false);

        Theme.Btn viewArenaBtn = new Theme.Btn("Lihat Arena", Theme.PANEL2);
        viewArenaBtn.setPreferredSize(new Dimension(150, 44));
        viewArenaBtn.addActionListener(e -> popup.dispose());

        Theme.Btn backHavenBtn = new Theme.Btn("Kembali ke Haven", Theme.GOLD_DARK);
        backHavenBtn.setForeground(Theme.GOLD);
        backHavenBtn.setPreferredSize(new Dimension(210, 44));
        backHavenBtn.addActionListener(e -> {
            popup.dispose();
            leave();
        });

        bottomBar.add(viewArenaBtn);
        bottomBar.add(backHavenBtn);

        outer.add(topBanner, BorderLayout.NORTH);
        outer.add(middle, BorderLayout.CENTER);
        outer.add(bottomBar, BorderLayout.SOUTH);

        popup.setContentPane(outer);
        popup.setVisible(true);
    }

    private JPanel rewardStatBox(String label, String value, Color color) {
        Theme.Card box = new Theme.Card(new BorderLayout(0, 4), Theme.PANEL2, 10);
        box.setBorder(new EmptyBorder(10, 12, 10, 12));
        box.add(Theme.label(label, Theme.sans(Font.BOLD, 11), Theme.MUTED), BorderLayout.NORTH);
        box.add(Theme.label(value, Theme.BOLD, color), BorderLayout.CENTER);
        return box;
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
        private CharacterImage.Pose mcPose = CharacterImage.Pose.IDLE;
        private Timer monsterAttackTimer;
        private int enemyOffsetX;
        private int enemyOffsetY;
        private float slashAlpha;

        BattleStage() { setOpaque(false); }

        void setEncounter(BattleSession session) {
            this.session = session;
            repaint();
        }

        void setMcPose(CharacterImage.Pose pose) {
            this.mcPose = pose;
            repaint();
        }

        /** Menjalankan animasi serangan untuk semua monster & boss di semua dungeon. */
        void triggerMonsterAttack(Runnable onImpact, Runnable onFinish) {
            if (monsterAttackTimer != null && monsterAttackTimer.isRunning()) {
                monsterAttackTimer.stop();
            }
            enemyOffsetX = 0;
            enemyOffsetY = 0;
            slashAlpha = 0f;

            final int[] frame = {0};
            final boolean[] impacted = {false};

            monsterAttackTimer = new Timer(20, e -> {
                frame[0]++;
                int f = frame[0];

                if (f <= 4) {
                    // Fase 1: Ancang-ancang mundur sedikit
                    double t = f / 4.0;
                    enemyOffsetX = (int) Math.round(14 * t);
                    enemyOffsetY = (int) Math.round(-3 * t);
                    slashAlpha = 0f;
                } else if (f <= 9) {
                    // Fase 2: Menerjang cepat ke kiri (ke arah MC)
                    double t = (f - 4) / 5.0;
                    double eased = 1.0 - Math.pow(1.0 - t, 2.0);
                    enemyOffsetX = (int) Math.round(14 - 86 * eased);
                    enemyOffsetY = (int) Math.round(-12 * Math.sin(t * Math.PI));
                    slashAlpha = f >= 7 ? 1.0f : 0f;
                } else if (f <= 16) {
                    // Fase 3: Kembali mulus ke posisi semula & efek tebasan memudar
                    double t = (f - 9) / 7.0;
                    double eased = t * t * (3.0 - 2.0 * t);
                    enemyOffsetX = (int) Math.round(-72 * (1.0 - eased));
                    enemyOffsetY = (int) Math.round(-4 * Math.sin((1.0 - t) * Math.PI));
                    slashAlpha = Math.max(0f, 1.0f - (float) t * 1.4f);
                } else {
                    enemyOffsetX = 0;
                    enemyOffsetY = 0;
                    slashAlpha = 0f;
                    repaint();
                    monsterAttackTimer.stop();
                    if (onFinish != null) {
                        onFinish.run();
                    }
                    return;
                }

                repaint();

                if (f == 8 && !impacted[0]) {
                    impacted[0] = true;
                    if (onImpact != null) {
                        onImpact.run();
                    }
                }
            });
            monsterAttackTimer.start();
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
            int mcX = width * 28 / 100;
            int enemyBaseX = width * 72 / 100;
            int enemyX = enemyBaseX + enemyOffsetX;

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

            int groundY = horizon + 2;

            // MC di sisi kiri arena
            int mcH = Math.max(115, Math.min(165, height * 66 / 100));
            int mcW = mcH * 220 / 280;
            Icon mcIcon = CharacterImage.sprite(mcPose, mcW, mcH);
            int mcDrawX = mcX - mcIcon.getIconWidth() / 2;
            int mcDrawY = Math.max(24, groundY - mcIcon.getIconHeight() + 4);
            g.setColor(new Color(7, 9, 13, 145));
            g.fillOval(mcX - mcW / 3, groundY - 7, mcW * 2 / 3, 14);
            mcIcon.paintIcon(this, g, mcDrawX, mcDrawY);

            // Monster di sisi kanan arena (bergerak dinamis saat menyerang)
            String enemy = session.getMonster().getName();
            boolean isBoss = session.getMode() == BattleSession.Mode.DUNGEON
                    && session.getFloor() == session.getFloorCount();
            int targetSize = Math.max(96, Math.min(134, height * (isBoss ? 62 : 54) / 100));
            Icon monsterIcon = MonsterImage.icon(enemy, targetSize);
            int iconW = monsterIcon.getIconWidth();
            int iconH = monsterIcon.getIconHeight();
            int iconX = enemyX - iconW / 2;
            int iconY = Math.max(30, groundY - iconH + 4) + enemyOffsetY;

            int shadowW = Math.max(54, iconW * 78 / 100);
            int shadowH = 14;
            g.setColor(new Color(7, 9, 13, 145));
            g.fillOval(enemyX - shadowW / 2, groundY - shadowH / 2, shadowW, shadowH);

            int auraW = iconW + 18;
            int auraH = iconH + 12;
            g.setColor(isBoss ? new Color(229, 185, 87, 42) : new Color(229, 185, 87, 22));
            g.fillOval(enemyX - auraW / 2, iconY + (iconH - auraH) / 2, auraW, auraH);

            monsterIcon.paintIcon(this, g, iconX, iconY);

            // Efek tebasan / cakaran serangan monster di dekat MC
            if (slashAlpha > 0f) {
                int alphaMain = Math.min(255, Math.round(230 * slashAlpha));
                int alphaGlow = Math.min(255, Math.round(130 * slashAlpha));
                int hitX = mcX + mcW / 4;
                int hitY = groundY - mcH / 2;

                g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(231, 90, 72, alphaGlow));
                g.drawLine(hitX + 26, hitY - 28, hitX - 24, hitY + 24);
                g.drawLine(hitX + 36, hitY - 10, hitX - 14, hitY + 36);

                g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(255, 226, 160, alphaMain));
                g.drawLine(hitX + 26, hitY - 28, hitX - 24, hitY + 24);
                g.drawLine(hitX + 36, hitY - 10, hitX - 14, hitY + 36);
            }

            String location = session.getLocationName().toUpperCase(Locale.ROOT);
            g.setFont(Theme.sans(Font.BOLD, 12));
            g.setColor(new Color(0xD4B46D));
            g.drawString(location, 22, 24);
            String progress = session.getMode() == BattleSession.Mode.DUNGEON
                    ? "LANTAI " + session.getFloor() + "/" + session.getFloorCount()
                    : "RONDE " + session.getRound();
            g.setColor(Theme.MUTED);
            g.drawString(progress, width - g.getFontMetrics().stringWidth(progress) - 22, 24);

            g.setFont(Theme.serif(Font.BOLD, 18));
            g.setColor(Theme.TEXT);
            String mcLabel = session.getPlayer().getName();
            g.drawString(mcLabel, mcX - g.getFontMetrics().stringWidth(mcLabel) / 2, height - 18);

            String label = isBoss ? "BOSS • " + enemy : enemy;
            g.setFont(Theme.serif(Font.BOLD, 20));
            g.setColor(isBoss ? Theme.GOLD : Theme.TEXT);
            FontMetrics enemyMetrics = g.getFontMetrics();
            g.drawString(label, enemyBaseX - enemyMetrics.stringWidth(label) / 2, height - 18);
            g.dispose();
        }
    }
}
