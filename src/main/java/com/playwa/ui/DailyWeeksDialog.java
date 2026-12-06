package com.playwa.ui;

import com.playwa.model.InventorySlot;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.service.DailyWeeksService;
import com.playwa.service.DailyWeeksService.ClaimResult;
import com.playwa.service.DailyWeeksService.DailyReward;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class DailyWeeksDialog extends JDialog {

    private static final Color BG_DARK = new Color(18, 16, 24);
    private static final Color CARD_IDLE = new Color(30, 27, 38);
    private static final Color CARD_ACTIVE = new Color(56, 42, 22);
    private static final Color CARD_CLAIMED = new Color(22, 36, 30);
    private static final Color ICON_BOX_BG = Theme.PANEL2;
    private static final Color GOLD_ACCENT = new Color(235, 185, 72);
    private static final Color CLAIMED_ACCENT = new Color(88, 196, 132);
    private static final Color TEXT_MAIN = new Color(240, 236, 226);
    private static final Color TEXT_MUTED = new Color(165, 160, 175);

    private final MainFrame ownerFrame;
    private final Player player;
    private final Services services;
    private final DailyWeeksService dailyWeeksService;
    private final Runnable onClaimSuccessCallback;

    private JPanel cardsGrid;
    private JScrollPane cardsScroll;
    private JLabel statusLabel;
    private JButton claimButton;

    public DailyWeeksDialog(
            MainFrame owner,
            Player player,
            Services services,
            DailyWeeksService dailyWeeksService,
            Runnable onClaimSuccessCallback
    ) {
        super(owner, "Daily Weeks — Hadiah Login 7 Hari", ModalityType.APPLICATION_MODAL);
        this.ownerFrame = owner;
        this.player = player;
        this.services = services;
        this.dailyWeeksService = dailyWeeksService != null ? dailyWeeksService : new DailyWeeksService();
        this.onClaimSuccessCallback = onClaimSuccessCallback;

        initComponents();
        refreshView();

        WindowSizing.initialize(this, owner, 900, 465, 720, 400);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { adaptRewardColumns(); }
        });
        SwingUtilities.invokeLater(this::adaptRewardColumns);
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel headerPanel = new JPanel(new BorderLayout(4, 4));
        headerPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("DAILY WEEKS (7 HARI)");
        titleLabel.setFont(Theme.serif(Font.BOLD, 22));
        titleLabel.setForeground(GOLD_ACCENT);

        JLabel subtitleLabel = new JLabel("Hadiah login harian & border profil eksklusif • Direset 1x sehari");
        subtitleLabel.setFont(Theme.SMALL);
        subtitleLabel.setForeground(TEXT_MUTED);

        headerPanel.add(titleLabel, BorderLayout.NORTH);
        headerPanel.add(subtitleLabel, BorderLayout.SOUTH);

        cardsGrid = new JPanel(new GridLayout(0, 7, 8, 8));
        cardsGrid.setOpaque(false);
        cardsScroll = Theme.scroll(cardsGrid);
        cardsScroll.setBorder(null);
        cardsScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        cardsScroll.getViewport().setOpaque(false);

        JPanel footerPanel = new JPanel(new BorderLayout(10, 10));
        footerPanel.setOpaque(false);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.BOLD);
        statusLabel.setForeground(TEXT_MAIN);

        JPanel buttonBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonBox.setOpaque(false);

        Theme.Btn closeButton = new Theme.Btn("Tutup", Theme.PANEL2);
        closeButton.addActionListener(e -> dispose());

        claimButton = new JButton("Claim");
        claimButton.setFocusPainted(false);
        claimButton.setFont(Theme.BOLD);
        claimButton.setBackground(GOLD_ACCENT);
        claimButton.setForeground(new Color(20, 18, 12));
        claimButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        claimButton.addActionListener(e -> handleClaim());

        buttonBox.add(closeButton);
        buttonBox.add(claimButton);

        footerPanel.add(statusLabel, BorderLayout.CENTER);
        footerPanel.add(buttonBox, BorderLayout.EAST);

        root.add(headerPanel, BorderLayout.NORTH);
        root.add(cardsScroll, BorderLayout.CENTER);
        root.add(footerPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void adaptRewardColumns() {
        if (cardsScroll == null) return;
        int width = cardsScroll.getViewport().getWidth();
        int columns = width >= 850 ? 7 : width >= 650 ? 4 : 3;
        GridLayout layout = (GridLayout) cardsGrid.getLayout();
        if (layout.getColumns() != columns) {
            cardsGrid.setLayout(new GridLayout(0, columns, 8, 8));
            cardsGrid.revalidate();
        }
    }

    private void handleClaim() {
        ClaimResult result = dailyWeeksService.claimToday(
                player,
                services.inventory(),
                services.items(),
                services.players()
        );

        if (result.success()) {
            statusLabel.setForeground(CLAIMED_ACCENT);
            statusLabel.setText(result.message());
            if (ownerFrame != null) {
                ownerFrame.reload();
                ownerFrame.toast(result.message());
            }
            if (onClaimSuccessCallback != null) {
                onClaimSuccessCallback.run();
            }
        } else {
            statusLabel.setForeground(new Color(240, 135, 110));
            statusLabel.setText(result.message());
        }
        refreshView();
    }

    private void refreshView() {
        cardsGrid.removeAll();

        List<DailyReward> rewards = dailyWeeksService.getWeeklyRewards();
        Set<Integer> claimedDays = new HashSet<>(dailyWeeksService.getClaimedDays(player));
        if (claimedDays.size() >= 7) {
            claimedDays.clear();
        }

        int activeDay = dailyWeeksService.getCurrentDayIndex(player);
        boolean canClaim = dailyWeeksService.canClaimToday(player);
        LocalDate lastClaim = dailyWeeksService.getLastClaimDate(player);

        Set<String> ownedItemNames = new HashSet<>();
        if (services != null && services.inventory() != null && player != null) {
            for (InventorySlot slot : services.inventory().list(player)) {
                if (slot.getItem() != null && slot.getItem().getName() != null) {
                    ownedItemNames.add(slot.getItem().getName().toLowerCase());
                }
            }
        }

        for (DailyReward reward : rewards) {
            int day = reward.dayNumber();
            boolean isClaimed = claimedDays.contains(day);
            boolean isClaimableToday = !isClaimed && (day == activeDay) && canClaim;

            ProfileBorder rewardBorder = reward.border();
            Optional<Item> catalogItem = rewardBorder == null
                    ? findCatalogItem(reward.itemName())
                    : Optional.empty();
            String canonicalName = catalogItem.map(Item::getName).orElse(reward.itemName());

            boolean alreadyOwned = rewardBorder != null
                    ? (player != null && player.getUnlockedBorders() != null
                    && player.getUnlockedBorders().contains(rewardBorder.getId()))
                    : (canonicalName != null && ownedItemNames.contains(canonicalName.toLowerCase()));

            cardsGrid.add(createDayCard(
                    reward,
                    rewardBorder,
                    catalogItem.orElse(null),
                    canonicalName,
                    isClaimableToday,
                    isClaimed,
                    alreadyOwned
            ));
        }

        claimButton.setText("Claim");
        if (canClaim) {
            claimButton.setEnabled(true);
            statusLabel.setForeground(GOLD_ACCENT);
            statusLabel.setText("Hari " + activeDay + " siap di-claim hari ini (" + LocalDate.now() + ").");
        } else {
            claimButton.setEnabled(false);
            statusLabel.setForeground(CLAIMED_ACCENT);
            statusLabel.setText(
                    "Sudah di-claim pada " + lastClaim + " • Reset otomatis besok (" + LocalDate.now().plusDays(1) + ")."
            );
        }

        cardsGrid.revalidate();
        cardsGrid.repaint();
    }

    private JPanel createDayCard(
            DailyReward reward,
            ProfileBorder rewardBorder,
            Item catalogItem,
            String canonicalItemName,
            boolean isClaimableToday,
            boolean isClaimed,
            boolean alreadyOwned
    ) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        Color rarityOrStateColor = rewardBorder != null
                ? GOLD_ACCENT
                : (catalogItem != null
                ? Theme.rarity(catalogItem.getRarity())
                : (isClaimableToday ? GOLD_ACCENT : isClaimed ? CLAIMED_ACCENT : new Color(65, 60, 78)));

        Color borderColor = isClaimableToday
                ? GOLD_ACCENT
                : isClaimed ? CLAIMED_ACCENT : rarityOrStateColor.darker();

        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, isClaimableToday ? 2 : 1),
                new EmptyBorder(10, 6, 10, 6)
        ));

        if (isClaimableToday) {
            card.setBackground(CARD_ACTIVE);
        } else if (isClaimed) {
            card.setBackground(CARD_CLAIMED);
        } else {
            card.setBackground(CARD_IDLE);
        }

        JLabel dayLbl = new JLabel(reward.title().toUpperCase(), SwingConstants.CENTER);
        dayLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        dayLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        dayLbl.setFont(Theme.sans(Font.BOLD, 12));
        dayLbl.setForeground(isClaimableToday ? GOLD_ACCENT : TEXT_MAIN);

        JPanel iconBox = new JPanel(new BorderLayout());
        iconBox.setBackground(ICON_BOX_BG);
        iconBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconBox.setPreferredSize(new Dimension(54, 54));
        iconBox.setMinimumSize(new Dimension(54, 54));
        iconBox.setMaximumSize(new Dimension(54, 54));
        iconBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(alreadyOwned ? CLAIMED_ACCENT : rarityOrStateColor.darker(), 1),
                new EmptyBorder(4, 4, 4, 4)
        ));

        JLabel iconLbl = new JLabel(buildRewardIcon(rewardBorder, canonicalItemName, 40), SwingConstants.CENTER);
        iconLbl.setOpaque(false);
        iconBox.add(iconLbl, BorderLayout.CENTER);

        JLabel goldLbl = new JLabel("+" + reward.goldReward() + " Gold", SwingConstants.CENTER);
        goldLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        goldLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        goldLbl.setFont(Theme.sans(Font.BOLD, 12));
        goldLbl.setForeground(new Color(250, 212, 115));

        String rewardText;
        Color rewardTextColor;
        if (rewardBorder != null) {
            rewardText = "Border<br/>" + rewardBorder.getDisplayName();
            rewardTextColor = GOLD_ACCENT;
        } else {
            String displayName = (canonicalItemName != null && !canonicalItemName.isBlank())
                    ? canonicalItemName
                    : reward.itemName();
            rewardText = (displayName != null && !displayName.isBlank() && reward.itemQuantity() > 0)
                    ? displayName + "<br/>x" + reward.itemQuantity()
                    : "-";
            rewardTextColor = catalogItem != null ? Theme.rarity(catalogItem.getRarity()) : TEXT_MUTED;
        }

        JLabel itemLbl = new JLabel(
                "<html><div style='text-align:center; width:100%;'>" + rewardText + "</div></html>",
                SwingConstants.CENTER
        );
        itemLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        itemLbl.setHorizontalAlignment(SwingConstants.CENTER);
        itemLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        itemLbl.setFont(Theme.SMALL);
        itemLbl.setForeground(rewardTextColor);

        String badgeText = isClaimableToday ? "BISA DI-CLAIM" : (isClaimed ? "TERKLAIM" : "MENUNGGU");
        Color badgeColor = isClaimableToday ? GOLD_ACCENT : (isClaimed ? CLAIMED_ACCENT : TEXT_MUTED);

        JLabel badgeLbl = new JLabel(badgeText, SwingConstants.CENTER);
        badgeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        badgeLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        badgeLbl.setFont(Theme.sans(Font.BOLD, 10));
        badgeLbl.setForeground(badgeColor);

        card.add(dayLbl);
        card.add(Box.createVerticalStrut(8));
        card.add(iconBox);
        card.add(Box.createVerticalStrut(8));
        card.add(goldLbl);
        card.add(Box.createVerticalStrut(6));
        card.add(itemLbl);
        card.add(Box.createVerticalGlue());
        card.add(badgeLbl);

        return card;
    }

    /** Mencari objek Item resmi dari katalog/database/inventory agar nama & rarity sama dengan Inventory/Pasar/Crafting. */
    private Optional<Item> findCatalogItem(String itemName) {
        if (itemName == null || itemName.isBlank()) {
            return Optional.empty();
        }
        String trimmed = itemName.trim();

        if (services != null && services.items() != null) {
            Optional<Item> exact = services.items().findByName(trimmed);
            if (exact.isPresent()) {
                return exact;
            }
            for (Item it : services.items().findAll()) {
                if (it.getName() != null && it.getName().equalsIgnoreCase(trimmed)) {
                    return Optional.of(it);
                }
            }
        }

        if (services != null && services.inventory() != null && player != null) {
            for (InventorySlot slot : services.inventory().list(player)) {
                Item invItem = slot.getItem();
                if (invItem != null && invItem.getName() != null
                        && invItem.getName().equalsIgnoreCase(trimmed)) {
                    return Optional.of(invItem);
                }
            }
        }

        return Optional.empty();
    }

    private Icon buildRewardIcon(ProfileBorder rewardBorder, String itemName, int size) {
        if (rewardBorder != null) {
            return rewardBorder.previewIcon(size);
        }
        if (itemName != null && !itemName.isBlank()) {
            try {
                Icon icon = ItemImage.icon(itemName, size);
                if (icon != null) {
                    return icon;
                }
            } catch (Exception ignored) {
            }
        }
        return Theme.icon("star", GOLD_ACCENT, size - 6);
    }
}
