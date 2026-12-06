package com.playwa.ui;

import com.playwa.activity.Activity;
import com.playwa.activity.ActivityResult;
import com.playwa.activity.BattleSession;
import com.playwa.dungeon.Dungeon;
import com.playwa.model.InventorySlot;
import com.playwa.model.Item;
import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.model.Usable;
import com.playwa.service.Crafting;
import com.playwa.service.DailyWeeksService;
import com.playwa.service.SessionManager;
import com.playwa.ui.ItemBrowser.Entry;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** Jendela utama: panggung Haven dengan navigasi samping bergaya jurnal perjalanan. */
public class MainFrame extends JFrame implements AccountPage.Host {
    private final Services s;
    private Player player;
    private final DailyWeeksService dailyWeeksService = new DailyWeeksService();
    private final CardLayout cards = new CardLayout();
    private final PageTransitionPanel pages = new PageTransitionPanel(cards);
    private String currentPageKey = null;
    private final Map<String, Page> map = new LinkedHashMap<>();
    private final Map<String, Theme.Btn> nav = new LinkedHashMap<>();
    private final Theme.Bar hp = new Theme.Bar(Theme.HP), sta = new Theme.Bar(Theme.STA);
    private final JLabel hpText = Theme.label("", Theme.SMALL, Theme.TEXT), staText = Theme.label("", Theme.SMALL, Theme.TEXT),
            goldText = Theme.label("", Theme.BOLD, Theme.GOLD), who = Theme.label("", Theme.BOLD, Theme.TEXT),
            lvl = Theme.label("", Theme.SMALL, Theme.MUTED), welcome = Theme.label("", Theme.TITLE, Theme.TEXT),
            toast = Theme.label(" ", Theme.BODY, Theme.GOLD);
    private final JLabel profileAvatar = new JLabel();
    private final javax.swing.Timer toastTimer = new javax.swing.Timer(4500, e -> toast.setText(" "));
    private final Theme.ScrollBody navBox = new Theme.ScrollBody(new BorderLayout());
    private final java.util.List<JLabel> navSectionLabels = new ArrayList<>();
    private final java.util.List<Box.Filler> navItemGaps = new ArrayList<>();
    private JPanel headerBar, headerBrand, headerStats;
    private JPanel navigationRail, railBrand, railBrandText, railProfileText;
    private JPanel regionBlock;
    private JScrollPane navScroll;
    private Theme.Card locationPlaque, railProfileCard;
    private JComponent locationSeal, railMark;
    private Theme.Btn logoutButton;
    private JLabel regionZoneLabel, regionNameLabel, regionSubtitleLabel;
    private JLabel railAvatar, railPlayerName, railPlayerLevel;
    private boolean compactHeader, compactNavigation;
    private String previousNavSection;

    public MainFrame(Services s, Player player) {
        this.s = s; this.player = player; toastTimer.setRepeats(false);
        restTimer = new javax.swing.Timer(REST_SECONDS_PER_STAMINA * 1000, e -> restTick());
        setTitle("Play W.A | World Adventure");
        WindowSizing.initialize(this, null, 1280, 800, 820, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        GameBackground root = new GameBackground(new BorderLayout());
        setContentPane(root);

        pages.setOpaque(false);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(14, 22, 12, 22));
        center.add(pages, BorderLayout.CENTER); center.add(toast, BorderLayout.SOUTH);
        root.add(topBar(), BorderLayout.NORTH);
        root.add(navigationRail(), BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);

        home = new HomePage(this);
        addPage("Home", welcome, home);
        addPage("Dungeon", Theme.label("Gerbang Dungeon", Theme.TITLE, Theme.TEXT), new DungeonPage(this));
        addPage("Inventory", Theme.label("Tas Petualang", Theme.TITLE, Theme.TEXT), new ItemBrowser(this::inventoryEntries));
        addPage("Shop", Theme.label("Pasar Haven", Theme.TITLE, Theme.TEXT), shopPage());
        addPage("Crafting", Theme.label("Bengkel Perajin", Theme.TITLE, Theme.TEXT), new ItemBrowser(this::craftEntries));
        addPage("Jurnal", Theme.label("Jurnal Petualang", Theme.TITLE, Theme.TEXT), new JournalPage(this::player, s.game()));
        registerPage("Akun", Theme.label("Profil Petualang", Theme.TITLE, Theme.TEXT), new AccountPage(this));
        reload(); show("Home");
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { adaptResponsiveLayout(); }
        });
        adaptResponsiveLayout();
        AudioManager.playLoop("/audio/lobby.wav");

        SwingUtilities.invokeLater(() -> {
            adaptResponsiveLayout();
            openDailyWeeksDialog();
        });
    }

    /** Membuka pop-up hadiah login harian (Daily Weeks). */
    public void openDailyWeeksDialog() {
        new DailyWeeksDialog(this, player, s, dailyWeeksService, this::reload).setVisible(true);
    }

    /** Kembali ke layar login (dipakai Logout dan setelah akun dihapus). */
    public void signOut() {
        SessionManager.clearSession();
        restTimer.stop();
        toastTimer.stop();

        AudioManager.resetMusicSettings();
        AudioManager.playLoop("/audio/lobby.wav");

        new AuthFrame(s).setVisible(true);
        dispose();
    }

    public Player player() { return player; }
    public boolean isResting() { return resting; }
    public Services services() { return s; }

    private <T extends JComponent & Page> void registerPage(
            String key,
            JLabel title,
            T page
    ) {
        JPanel wrap = new JPanel(new BorderLayout(0, 16));
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(4, 4, 4, 4));

        title.setFont(Theme.serif(Font.BOLD, 30));
        title.setForeground(Theme.TEXT);

        wrap.add(title, BorderLayout.NORTH);
        wrap.add(page, BorderLayout.CENTER);

        SmoothScroll.applyRecursively(wrap);

        pages.add(wrap, key);
        map.put(key, page);
    }

    private <T extends JComponent & Page> void addPage(
            String key,
            JLabel title,
            T page
    ) {
        registerPage(key, title, page);

        Theme.Btn button = new Theme.Btn(navLabel(key), Theme.SIDE);

        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setHorizontalTextPosition(SwingConstants.RIGHT);
        button.setVerticalTextPosition(SwingConstants.CENTER);
        button.setIcon(Theme.icon(navIcon(key), Theme.MUTED, 19));
        button.setIconTextGap(12);
        button.setFont(Theme.sans(Font.BOLD, 14));
        button.setForeground(Theme.TEXT);
        button.setBorder(new EmptyBorder(10, 14, 10, 12));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        button.setPreferredSize(new Dimension(190, 54));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Buka halaman " + key);

        button.addActionListener(e -> show(key));

        nav.put(key, button);
        String section = navSection(key);
        if (!section.equals(previousNavSection)) {
            JLabel heading = Theme.label(section, Theme.sans(Font.BOLD, 10), new Color(0x8D96A8));
            heading.setBorder(new EmptyBorder(previousNavSection == null ? 10 : 17, 12, 7, 0));
            heading.setAlignmentX(Component.LEFT_ALIGNMENT);
            navSectionLabels.add(heading);
            navBox.add(heading);
            previousNavSection = section;
        }
        navBox.add(button);
        Box.Filler itemGap = (Box.Filler) Box.createVerticalStrut(4);
        navItemGaps.add(itemGap);
        navBox.add(itemGap);
    }

    private String navSection(String key) {
        return switch (key) {
            case "Home" -> "HAVEN OUTPOST";
            case "Dungeon" -> "PETUALANGAN";
            case "Inventory", "Shop", "Crafting" -> "PERLENGKAPAN";
            default -> "CATATAN";
        };
    }

    private JPanel topBar() {
        JPanel bar = new JPanel(new BorderLayout(28, 0));
        bar.setBackground(Theme.SIDE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                new EmptyBorder(12, 22, 12, 24)
        ));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.add(new HavenMark(48), BorderLayout.WEST);

        JPanel wordmark = new JPanel();
        wordmark.setOpaque(false);
        wordmark.setLayout(new BoxLayout(wordmark, BoxLayout.Y_AXIS));
        wordmark.add(Theme.label("PLAY W.A", Theme.serif(Font.BOLD, 28), Theme.GOLD));
        wordmark.add(Box.createVerticalStrut(2));
        wordmark.add(Theme.label("WORLD ADVENTURE  •  HAVEN FRONTIER", Theme.sans(Font.BOLD, 12), Theme.MUTED));

        brand.add(wordmark, BorderLayout.CENTER);

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        stats.setOpaque(false);

        Theme.Card traveler = new Theme.Card(new BorderLayout(8, 0), Theme.PANEL, 7);
        profileAvatar.setIcon(ProfileBorder.decorateAvatar(
                CharacterImage.avatar(38), player.getEquippedBorder(), 38
        ));
        profileAvatar.setPreferredSize(new Dimension(38, 38));
        who.setFont(Theme.serif(Font.BOLD, 16));
        who.setForeground(Theme.TEXT);
        lvl.setFont(Theme.sans(Font.BOLD, 11));
        lvl.setForeground(Theme.MUTED);
        JPanel travelerText = new JPanel();
        travelerText.setOpaque(false);
        travelerText.setLayout(new BoxLayout(travelerText, BoxLayout.Y_AXIS));
        travelerText.add(Theme.label("PETUALANG", Theme.sans(Font.BOLD, 9), Theme.GOLD));
        travelerText.add(who);
        travelerText.add(lvl);
        traveler.add(profileAvatar, BorderLayout.WEST);
        traveler.add(travelerText, BorderLayout.CENTER);
        traveler.setPreferredSize(new Dimension(178, 48));
        makeProfileClickable(traveler);
        stats.add(traveler);

        stats.add(createTopStat("VITALITAS", hp, hpText, Theme.HP));
        stats.add(createTopStat("STAMINA", sta, staText, Theme.STA));

        Theme.Card goldPanel = new Theme.Card(new FlowLayout(FlowLayout.CENTER, 9, 2), Theme.PANEL, 10);
        goldPanel.add(new CoinMark());
        goldPanel.add(Theme.label("GOLD", Theme.sans(Font.BOLD, 12), Theme.MUTED));
        goldPanel.add(goldText);
        stats.add(goldPanel);

        Theme.Btn dailyWeeksButton = new Theme.Btn("", Theme.PANEL2);
        dailyWeeksButton.setIcon(new CalendarIcon(Theme.GOLD, 21));
        dailyWeeksButton.setPreferredSize(new Dimension(46, 42));
        dailyWeeksButton.setMinimumSize(new Dimension(46, 42));
        dailyWeeksButton.setMaximumSize(new Dimension(46, 42));
        dailyWeeksButton.setToolTipText("Daily Weeks");
        dailyWeeksButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dailyWeeksButton.addActionListener(e -> openDailyWeeksDialog());
        stats.add(dailyWeeksButton);

        Theme.Btn settingsButton = new Theme.Btn("", Theme.PANEL2);
        settingsButton.setIcon(new GearIcon(Theme.GOLD, 22));
        settingsButton.setPreferredSize(new Dimension(46, 42));
        settingsButton.setMinimumSize(new Dimension(46, 42));
        settingsButton.setMaximumSize(new Dimension(46, 42));
        settingsButton.setToolTipText("Pengaturan Musik");
        settingsButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        settingsButton.addActionListener(e -> new MusicSettingsDialog(this).setVisible(true));
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        tools.setOpaque(false);
        tools.add(dailyWeeksButton);
        tools.add(settingsButton);
        stats.add(tools);

        bar.add(brand, BorderLayout.WEST);
        bar.add(stats, BorderLayout.EAST);

        headerBar = bar;
        headerBrand = brand;
        headerStats = stats;

        return bar;
    }

    private String navLabel(String key) {
        return switch (key) {
            case "Home" -> "Lobby";
            case "Dungeon" -> "Dungeon";
            case "Inventory" -> "Inventory";
            case "Shop" -> "Pasar";
            case "Crafting" -> "Crafting";
            case "Jurnal" -> "Jurnal";
            default -> key;
        };
    }

    private String navIcon(String key) {
        return switch (key) {
            case "Home" -> "compass";
            case "Dungeon" -> "sword";
            case "Inventory" -> "inventory";
            case "Shop" -> "shop";
            case "Crafting" -> "crafting";
            case "Jurnal" -> "book";
            default -> "star";
        };
    }

    private static final class CoinMark extends JComponent {
        CoinMark() { setPreferredSize(new Dimension(22, 22)); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create(); Theme.smooth(g);
            g.setColor(new Color(0xA87B2D)); g.fillOval(2, 2, 18, 18);
            g.setColor(new Color(0xF5D888)); g.setStroke(new BasicStroke(1.2f)); g.drawOval(2, 2, 18, 18);
            g.setFont(Theme.serif(Font.BOLD, 14)); FontMetrics fm = g.getFontMetrics();
            g.drawString("G", 11 - fm.stringWidth("G") / 2, 15); g.dispose();
        }
    }

    private JPanel createTopStat(String title, Theme.Bar progress, JLabel value, Color color) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(128, 43));
        JLabel heading = Theme.label(title, Theme.sans(Font.BOLD, 12), color);
        progress.setPreferredSize(new Dimension(90, 8));
        JPanel valuePanel = new JPanel(new BorderLayout(8, 0)); valuePanel.setOpaque(false);
        valuePanel.add(progress, BorderLayout.CENTER); valuePanel.add(value, BorderLayout.EAST);
        panel.add(heading, BorderLayout.NORTH); panel.add(valuePanel, BorderLayout.CENTER);
        return panel;
    }

    private void makeProfileClickable(Component component) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (component instanceof JComponent swingComponent) {
            swingComponent.setToolTipText("Buka profil dan pengaturan akun");
        }
        component.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) show("Akun");
            }
        });
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) makeProfileClickable(child);
        }
    }

    private JPanel navigationRail() {
        navigationRail = new JPanel(new BorderLayout(0, 12));
        navigationRail.setOpaque(true);
        navigationRail.setBackground(Theme.SIDE);
        navigationRail.setPreferredSize(new Dimension(230, 0));
        navigationRail.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE),
                new EmptyBorder(14, 12, 14, 12)
        ));

        navBox.setOpaque(false);
        navBox.setLayout(new BoxLayout(navBox, BoxLayout.Y_AXIS));
        navScroll = Theme.scroll(navBox);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        Theme.applyScrollBarTheme(navScroll, 3, 2);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));

        railBrand = new JPanel(new BorderLayout(10, 0));
        railBrand.setOpaque(false);
        railMark = new HavenMark(42);
        railBrand.add(railMark, BorderLayout.WEST);
        railBrandText = new JPanel();
        railBrandText.setOpaque(false);
        railBrandText.setLayout(new BoxLayout(railBrandText, BoxLayout.Y_AXIS));
        railBrandText.add(Theme.label("HAVEN", Theme.sans(Font.BOLD, 10), Theme.GOLD));
        railBrandText.add(Box.createVerticalStrut(2));
        railBrandText.add(Theme.label("Frontier Outpost", Theme.serif(Font.BOLD, 16), Theme.TEXT));
        railBrand.add(railBrandText, BorderLayout.CENTER);
        north.add(railBrand);
        north.add(Box.createVerticalStrut(14));

        locationPlaque = new Theme.Card(new BorderLayout(10, 0), new Color(0x171B24), 8);
        locationPlaque.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x685638)),
                new EmptyBorder(7, 7, 7, 7)
        ));
        locationSeal = new RegionSeal(42);
        JPanel regionText = new JPanel();
        regionText.setOpaque(false);
        regionText.setLayout(new BoxLayout(regionText, BoxLayout.Y_AXIS));
        regionZoneLabel = Theme.label("ZONA AMAN  •  01", Theme.sans(Font.BOLD, 9), Theme.GOLD);
        regionNameLabel = Theme.label("Haven Outpost", Theme.serif(Font.BOLD, 15), Theme.TEXT);
        regionSubtitleLabel = Theme.label("Pos perbatasan", Theme.sans(Font.PLAIN, 11), Theme.MUTED);
        regionText.add(regionZoneLabel);
        regionText.add(Box.createVerticalStrut(2));
        regionText.add(regionNameLabel);
        regionText.add(regionSubtitleLabel);
        locationPlaque.add(locationSeal, BorderLayout.WEST);
        locationPlaque.add(regionText, BorderLayout.CENTER);
        regionBlock = new JPanel();
        regionBlock.setOpaque(false);
        regionBlock.setLayout(new BoxLayout(regionBlock, BoxLayout.Y_AXIS));
        regionBlock.add(locationPlaque);
        regionBlock.add(Box.createVerticalStrut(12));
        north.add(regionBlock);
        north.add(Box.createVerticalStrut(2));
        north.add(new Theme.Divider());
        navigationRail.add(north, BorderLayout.NORTH);
        navigationRail.add(navScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));

        railProfileCard = new Theme.Card(new BorderLayout(9, 0), Theme.PANEL, 8);
        railAvatar = new JLabel(ProfileBorder.decorateAvatar(
                CharacterImage.avatar(38), player.getEquippedBorder(), 38
        ));
        railAvatar.setPreferredSize(new Dimension(38, 38));
        JPanel playerText = new JPanel();
        playerText.setOpaque(false);
        playerText.setLayout(new BoxLayout(playerText, BoxLayout.Y_AXIS));
        playerText.add(Theme.label("PETUALANG", Theme.sans(Font.BOLD, 9), Theme.GOLD));
        railPlayerName = Theme.label(player.getName(), Theme.serif(Font.BOLD, 14), Theme.TEXT);
        railPlayerLevel = Theme.label("LEVEL " + player.getLevel(), Theme.sans(Font.BOLD, 10), Theme.MUTED);
        playerText.add(railPlayerName);
        playerText.add(railPlayerLevel);
        railProfileText = playerText;
        railProfileCard.add(railAvatar, BorderLayout.WEST);
        railProfileCard.add(playerText, BorderLayout.CENTER);
        railProfileCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        makeProfileClickable(railProfileCard);
        footer.add(railProfileCard);
        footer.add(Box.createVerticalStrut(8));

        logoutButton = new Theme.Btn("Keluar", Theme.RED);
        logoutButton.setIcon(Theme.icon("account", Theme.TEXT, 17));
        logoutButton.setIconTextGap(9);
        logoutButton.setHorizontalAlignment(SwingConstants.LEFT);
        logoutButton.setBorder(new EmptyBorder(10, 14, 10, 12));
        logoutButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        logoutButton.setPreferredSize(new Dimension(190, 48));
        logoutButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutButton.addActionListener(e -> {
            boolean confirmed = GameDialog.confirm(
                    this,
                    "Keluar dari Permainan",
                    "Apakah kamu yakin ingin keluar dari permainan dan kembali ke layar masuk?",
                    "Keluar",
                    Theme.RED
            );
            if (confirmed) signOut();
        });
        footer.add(logoutButton);
        navigationRail.add(footer, BorderLayout.SOUTH);
        return navigationRail;
    }

    /** Menyesuaikan header dan rel navigasi saat ruang layar menyempit. */
    private void adaptResponsiveLayout() {
        int width = getContentPane() != null ? getContentPane().getWidth() : getWidth();
        if (width <= 0) width = getWidth();
        if (width <= 0) return;

        boolean stackHeader = width < 1180;
        if (headerBar != null && stackHeader != compactHeader) {
            headerBar.removeAll();
            headerBar.setLayout(new BorderLayout(stackHeader ? 0 : 28, stackHeader ? 8 : 0));
            if (stackHeader) {
                headerStats.setLayout(new GridLayout(0, 3, 8, 6));
                headerStats.setBorder(new EmptyBorder(0, 0, 2, 0));
                headerBar.add(headerBrand, BorderLayout.NORTH);
                headerBar.add(headerStats, BorderLayout.SOUTH);
            } else {
                headerStats.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                headerStats.setBorder(new EmptyBorder(0, 0, 0, 0));
                headerBar.add(headerBrand, BorderLayout.WEST);
                headerBar.add(headerStats, BorderLayout.EAST);
            }
            compactHeader = stackHeader;
            headerBar.revalidate();
        }

        int railHeight = navigationRail != null ? navigationRail.getHeight() : getHeight();
        if (railHeight <= 0) railHeight = getHeight() - 100;
        boolean compactVerticalRail = railHeight < 760;
        boolean denseVerticalRail = railHeight < 650;
        boolean compactSideRail = width < 900;
        int railWidth = compactSideRail ? 88 : 230;
        if (navigationRail != null && compactSideRail != compactNavigation) {
            navigationRail.setPreferredSize(new Dimension(railWidth, 0));
            navigationRail.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE),
                    new EmptyBorder(14, compactSideRail ? 6 : 12, 14, compactSideRail ? 6 : 12)
            ));
            railBrand.removeAll();
            railBrand.setLayout(new BorderLayout(compactSideRail ? 0 : 10, 0));
            if (compactSideRail) {
                railBrand.add(railMark, BorderLayout.CENTER);
            } else {
                railBrand.add(railMark, BorderLayout.WEST);
                railBrand.add(railBrandText, BorderLayout.CENTER);
            }
            railProfileCard.removeAll();
            railProfileCard.setPreferredSize(compactSideRail ? new Dimension(62, 54) : new Dimension(204, 56));
            railProfileCard.setLayout(new BorderLayout(compactSideRail ? 0 : 9, 0));
            if (compactSideRail) {
                railProfileCard.add(railAvatar, BorderLayout.CENTER);
            } else {
                railProfileCard.add(railAvatar, BorderLayout.WEST);
                railProfileCard.add(railProfileText, BorderLayout.CENTER);
            }
            logoutButton.setText(compactSideRail ? "" : "Keluar");
            logoutButton.setHorizontalAlignment(compactSideRail ? SwingConstants.CENTER : SwingConstants.LEFT);
            logoutButton.setIconTextGap(compactSideRail ? 0 : 9);
            logoutButton.setBorder(new EmptyBorder(10, compactSideRail ? 6 : 14, 10, compactSideRail ? 6 : 12));
            logoutButton.setPreferredSize(compactSideRail ? new Dimension(62, 48) : new Dimension(204, 48));
            compactNavigation = compactSideRail;
        }

        if (navigationRail != null) {
            regionBlock.setVisible(!compactSideRail && !compactVerticalRail);
            for (int i = 0; i < navSectionLabels.size(); i++) {
                JLabel section = navSectionLabels.get(i);
                section.setVisible(!compactSideRail);
                int top = compactVerticalRail ? (i == 0 ? 4 : 7) : (i == 0 ? 10 : 17);
                int bottom = compactVerticalRail ? 3 : 7;
                section.setBorder(new EmptyBorder(top, 12, bottom, 0));
            }
            int buttonHeight = denseVerticalRail ? 42 : compactVerticalRail ? 46 : 52;
            int buttonInset = denseVerticalRail ? 6 : compactVerticalRail ? 8 : 10;
            int gapHeight = denseVerticalRail ? 1 : compactVerticalRail ? 2 : 4;
            for (Box.Filler gap : navItemGaps) {
                Dimension size = new Dimension(0, gapHeight);
                gap.changeShape(size, size, size);
            }
            navigationRail.setPreferredSize(new Dimension(railWidth, 0));
            int buttonWidth = compactSideRail ? 62 : 204;
            for (Map.Entry<String, Theme.Btn> entry : nav.entrySet()) {
                Theme.Btn button = entry.getValue();
                button.setText(compactSideRail ? "" : navLabel(entry.getKey()));
                button.setHorizontalAlignment(compactSideRail ? SwingConstants.CENTER : SwingConstants.LEFT);
                button.setIconTextGap(compactSideRail ? 0 : 12);
                button.setBorder(new EmptyBorder(buttonInset, compactSideRail ? 8 : 14,
                        buttonInset, compactSideRail ? 8 : 12));
                button.setPreferredSize(new Dimension(buttonWidth, buttonHeight));
                button.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttonHeight));
                button.setIcon(Theme.icon(navIcon(entry.getKey()), button.isSelected() ? Theme.GOLD : Theme.MUTED,
                        compactSideRail ? 19 : 18));
                button.setToolTipText(compactSideRail ? navLabel(entry.getKey()) : "Buka halaman " + navLabel(entry.getKey()));
            }
            if (railPlayerName != null) {
                String name = player.getName();
                railPlayerName.setText(name.length() > 14 ? name.substring(0, 13) + "…" : name);
                railPlayerName.setToolTipText(name);
                railPlayerLevel.setText("LEVEL " + player.getLevel());
                railAvatar.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(38), player.getEquippedBorder(), 38));
            }
            navigationRail.revalidate();
        }

        if (headerBar != null) headerBar.revalidate();
        if (home != null) home.adaptToWidth(width - railWidth);
        revalidate();
    }

    /** Medali peta Haven untuk menandai lokasi aman pada rel navigasi. */
    private static final class RegionSeal extends JComponent {
        private final int size;

        RegionSeal(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            double scale = Math.min(getWidth(), getHeight()) / 52.0;
            g.translate((getWidth() - 52 * scale) / 2, (getHeight() - 52 * scale) / 2);
            g.scale(scale, scale);

            g.setColor(new Color(0x1C222D));
            g.fillOval(2, 2, 48, 48);
            g.setColor(new Color(0x9A7940));
            g.setStroke(new BasicStroke(1.3f));
            g.drawOval(2, 2, 48, 48);
            g.setColor(new Color(0x4E5E4A));
            g.fillPolygon(new int[]{8, 18, 24, 34, 45}, new int[]{34, 20, 29, 16, 34}, 5);
            g.setColor(new Color(0x8A7650));
            g.fillPolygon(new int[]{8, 17, 24, 32, 45}, new int[]{38, 29, 34, 25, 38}, 5);
            g.setColor(new Color(0xC8A75F));
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(8, 39, 44, 39);
            g.drawLine(13, 13, 19, 13);
            g.drawLine(16, 10, 16, 16);
            g.setColor(new Color(0xF0CB72));
            g.fillOval(34, 11, 5, 5);
            g.setColor(new Color(0xF0CB72));
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(36, 16, 32, 23);
            g.dispose();
        }
    }

    private ShopPage shopPage() {
        ItemBrowser buy = new ItemBrowser(this::buyEntries), sell = new ItemBrowser(this::sellEntries);
        CardLayout cl = new CardLayout(); JPanel body = new JPanel(cl); body.setOpaque(false);
        body.add(buy, "buy"); body.add(sell, "sell");
        Theme.Btn b1 = new Theme.Btn("Beli", new Color(0x3A4160)), b2 = new Theme.Btn("Jual", Theme.PANEL2);
        b1.addActionListener(e -> { cl.show(body, "buy"); b1.setBase(new Color(0x3A4160)); b2.setBase(Theme.PANEL2); });
        b2.addActionListener(e -> { cl.show(body, "sell"); b2.setBase(new Color(0x3A4160)); b1.setBase(Theme.PANEL2); });
        JPanel tg = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); tg.setOpaque(false); tg.add(b1); tg.add(b2);
        return new ShopPage(tg, body, buy, sell);
    }

    private static class ShopPage extends JPanel implements Page {
        private final ItemBrowser buy, sell;
        ShopPage(JPanel toggles, JPanel body, ItemBrowser buy, ItemBrowser sell) {
            super(new BorderLayout(0, 12)); this.buy = buy; this.sell = sell; setOpaque(false);
            add(toggles, BorderLayout.NORTH); add(body, BorderLayout.CENTER);
        }
        @Override public void refresh() { buy.refresh(); sell.refresh(); }
    }

    private String info(Item it) { return it.getRarity().getLabel() + " - " + it.getDescription(); }

    private List<Entry> inventoryEntries() {
        List<Entry> out = new ArrayList<>();
        for (InventorySlot sl : s.inventory().list(player)) {
            Item it = sl.getItem();
            out.add(new Entry(it.getName(), it.getCategory(), info(it), Theme.rarity(it.getRarity()),
                    player.isEquipped(it.getName()) ? "Terpasang" : "", "x" + sl.getQuantity(), it instanceof Usable ? "Pakai" : "", true,
                    () -> { toast(s.inventory().useItem(player, it)); reload(); }));
        }
        return out;
    }

    private List<Entry> buyEntries() {
        List<Entry> out = new ArrayList<>();
        for (Item it : s.shop().catalog()) {
            out.add(new Entry(
                    it.getName(),
                    it.getCategory(),
                    info(it),
                    Theme.rarity(it.getRarity()),
                    "",
                    it.getPrice() + " gold",
                    "Beli",
                    true,
                    () -> {
                        Integer quantity = GameDialog.promptQuantity(this, "Beli " + it.getName(), "Jumlah beli");
                        if (quantity == null) return;

                        long totalCost = (long) it.getPrice() * quantity;
                        if (player.getGold() < totalCost) {
                            GameDialog.alert(
                                    this,
                                    "Gold Tidak Mencukupi",
                                    "Gold kamu (" + player.getGold() + " gold) tidak cukup untuk membeli "
                                            + quantity + "x " + it.getName() + " seharga " + totalCost + " gold.",
                                    Theme.HP
                            );
                            return;
                        }

                        toast(s.shop().buyItem(player, it.getName(), quantity));
                        reload();
                    }
            ));
        }
        return out;
    }

    private List<Entry> sellEntries() {
        List<Entry> out = new ArrayList<>();
        for (InventorySlot sl : s.inventory().list(player)) {
            Item it = sl.getItem();
            out.add(new Entry(it.getName(), it.getCategory(), "Dimiliki x" + sl.getQuantity(), Theme.rarity(it.getRarity()),
                    player.isEquipped(it.getName()) ? "Terpasang" : "", s.shop().sellPrice(it) + " gold", "Jual", true,
                    () -> {
                        Integer quantity = chooseQuantity("Jual " + it.getName(), sl.getQuantity());
                        if (quantity == null) return;
                        toast(s.shop().sellItem(player, it.getName(), quantity));
                        reload();
                    }));
        }
        return out;
    }

    private Integer chooseQuantity(String title, int maximum) {
        return GameDialog.promptQuantity(this, title, "Jumlah", maximum);
    }

    private List<Entry> craftEntries() {
        Map<String, Integer> owned = new HashMap<>();
        s.inventory().list(player).forEach(sl -> owned.put(sl.getItem().getName(), sl.getQuantity()));
        List<Entry> out = new ArrayList<>();
        for (Crafting.Recipe r : s.crafting().recipes()) {
            Item it = s.items().findByName(r.result()).orElse(null);
            if (it == null) continue;
            boolean can = true; StringBuilder mats = new StringBuilder();
            for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) {
                int have = owned.getOrDefault(e.getKey(), 0);
                if (have < e.getValue()) can = false;
                mats.append(mats.length() == 0 ? "" : ", ").append(e.getKey()).append(' ').append(have).append('/').append(e.getValue());
            }
            out.add(new Entry(it.getName(), it.getCategory(), it.getDescription() + "\nBahan: " + mats, Theme.rarity(it.getRarity()),
                    "", "", "Craft", can, () -> { toast(s.crafting().craftItem(player, r.result())); reload(); }));
        }
        return out;
    }

    public static final int REST_SECONDS_PER_STAMINA = 2;
    private javax.swing.Timer restTimer;
    private boolean resting;
    private HomePage home;
    private boolean busy;

    public void run(Activity a) {
        if (resting) { toast("Hentikan istirahat dulu (klik Berhenti)."); return; }
        if (busy) { toast("Tunggu petualangan selesai..."); return; }
        busy = true;
        toast("Petualangan dimulai...");
        new SwingWorker<ActivityResult, Void>() {
            @Override protected ActivityResult doInBackground() {
                return s.game().perform(player, a);
            }
            @Override protected void done() {
                try {
                    ActivityResult result = get();
                    new ExploreResultDialog(MainFrame.this, player, result).setVisible(true);
                    busy = false;
                    reload();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt(); busy = false; error(ex);
                } catch (java.util.concurrent.ExecutionException ex) {
                    busy = false; error(new Exception(ex.getCause()));
                }
            }
        }.execute();
    }

    public void startHunt() {
        openBattle(() -> s.game().startHunt(player));
    }

    public void startDungeon(Dungeon dungeon) {
        openBattle(() -> s.game().startDungeon(player, dungeon));
    }

    private void openBattle(java.util.function.Supplier<BattleSession> begin) {
        if (resting) { toast("Selesaikan istirahat dulu sebelum bertarung."); return; }
        if (busy) { toast("Tunggu aktivitas sebelumnya selesai."); return; }
        try {
            BattleSession session = begin.get();
            updateBars();
            busy = true;
            new BattleDialog(this, session, s, () -> { busy = false; reload(); }).setVisible(true);
        } catch (IllegalArgumentException ex) {
            busy = false;
            toast(ex.getMessage());
        } catch (RuntimeException ex) {
            busy = false;
            error(ex);
        }
    }

    public boolean rest() {
        if (busy) { toast("Tunggu petualangan selesai..."); return false; }
        if (resting) { stopRest("Kamu berhenti beristirahat."); return false; }
        if (player.getStamina() >= player.getMaxStamina() && player.getHp() >= player.getMaxHp()) {
            toast("Kamu sudah segar, tidak perlu istirahat."); return false;
        }
        resting = true;
        toast("Istirahat dimulai • +1 stamina tiap " + REST_SECONDS_PER_STAMINA + " detik.");
        home.setResting(true, restInfo());
        restTimer.start();
        return true;
    }

    private void restTick() {
        player.restoreStamina(1);
        player.heal(Math.max(1, player.getMaxHp() / 50));
        s.players().save(player);
        updateBars();
        boolean full = player.getStamina() >= player.getMaxStamina() && player.getHp() >= player.getMaxHp();
        if (full) stopRest("Kamu merasa segar kembali!"); else home.setResting(true, restInfo());
    }

    private void stopRest(String message) {
        restTimer.stop(); resting = false;
        home.setResting(false, "");
        toast(message + " • " + restInfo() + " • HP " + player.getHp() + "/" + player.getMaxHp());
    }

    private String restInfo() { return "STA " + player.getStamina() + "/" + player.getMaxStamina(); }

    public void toast(String msg) { toast.setText(msg); toastTimer.restart(); }

    private void error(Exception ex) {
        GameDialog.alert(this, "Terjadi Kesalahan", String.valueOf(ex.getMessage()), Theme.HP);
    }

    private void updateBars() {
        hp.set(player.getHp(), player.getMaxHp()); hpText.setText(player.getHp() + "/" + player.getMaxHp());
        sta.set(player.getStamina(), player.getMaxStamina()); staText.setText(player.getStamina() + "/" + player.getMaxStamina());
        goldText.setText(player.getGold() + " gold");
    }

    public void reload() {
        player = s.players().findById(player.getId()).orElseThrow();
        profileAvatar.setIcon(ProfileBorder.decorateAvatar(
                CharacterImage.avatar(38), player.getEquippedBorder(), 38
        ));
        updateBars();
        String playerName = player.getName();
        who.setText(playerName.length() > 12 ? playerName.substring(0, 11) + "…" : playerName);
        who.setToolTipText(playerName);
        lvl.setText("LEVEL " + player.getLevel());
        if (railPlayerName != null) {
            railPlayerName.setText(playerName.length() > 14 ? playerName.substring(0, 13) + "…" : playerName);
            railPlayerName.setToolTipText(playerName);
            railPlayerLevel.setText("LEVEL " + player.getLevel());
            railAvatar.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(38), player.getEquippedBorder(), 38));
        }
        welcome.setText("HAVEN OUTPOST");
        map.values().forEach(Page::refresh);
        SmoothScroll.applyRecursively(pages);
    }

    private void show(String key) {
        if (busy) {
            toast("Tunggu aktivitas selesai terlebih dahulu.");
            return;
        }
        if (!map.containsKey(key)) {
            return;
        }

        boolean animate = currentPageKey != null && !currentPageKey.equals(key);
        if (animate) {
            pages.captureBeforeSwitch();
        }

        cards.show(pages, key);
        currentPageKey = key;

        nav.forEach((name, button) -> {
            boolean active = name.equals(key);
            button.setSelected(active);
            button.setBase(active ? Theme.GOLD_DARK : Theme.PANEL2);
            button.setForeground(active ? Theme.GOLD : Theme.TEXT);
            button.setIcon(Theme.icon(navIcon(name), active ? Theme.GOLD : Theme.MUTED, 17));
        });

        map.get(key).refresh();
        SmoothScroll.applyRecursively(pages);

        if (animate) {
            pages.playTransition();
        }
    }

    /** Panel dengan CardLayout yang menampilkan transisi fade + slide halus saat berganti halaman. */
    private static final class PageTransitionPanel extends JPanel {
        private BufferedImage previousSnapshot;
        private float progress = 1.0f;
        private final javax.swing.Timer transitionTimer;

        PageTransitionPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            transitionTimer = new javax.swing.Timer(14, e -> {
                progress += 0.085f;
                if (progress >= 1.0f) {
                    progress = 1.0f;
                    previousSnapshot = null;
                    ((javax.swing.Timer) e.getSource()).stop();
                }
                repaint();
            });
        }

        void captureBeforeSwitch() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                previousSnapshot = null;
                return;
            }
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            super.paint(g2);
            g2.dispose();
            previousSnapshot = img;
        }

        void playTransition() {
            if (previousSnapshot == null) {
                progress = 1.0f;
                repaint();
                return;
            }
            progress = 0.0f;
            if (!transitionTimer.isRunning()) {
                transitionTimer.start();
            }
        }

        @Override
        public void paint(Graphics g) {
            if (progress >= 1.0f || previousSnapshot == null) {
                super.paint(g);
                return;
            }

            // Ease-out cubic agar transisi melambat lembut di akhir
            float eased = 1.0f - (float) Math.pow(1.0f - progress, 3);
            int w = getWidth();
            int h = getHeight();

            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);

            // Gambar halaman lama yang memudar dan bergeser sedikit ke atas
            float oldAlpha = Math.max(0.0f, 1.0f - eased);
            int oldOffsetY = Math.round(-10.0f * eased);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, oldAlpha));
            g2.drawImage(previousSnapshot, 0, oldOffsetY, null);

            // Gambar halaman baru yang muncul (fade-in) dan naik dari bawah (+14px -> 0px)
            if (w > 0 && h > 0) {
                BufferedImage nextImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D ng = nextImg.createGraphics();
                super.paint(ng);
                ng.dispose();

                int newOffsetY = Math.round(14.0f * (1.0f - eased));
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, eased));
                g2.drawImage(nextImg, 0, newOffsetY, null);
            }

            g2.dispose();
        }
    }

    private static final class CalendarIcon implements Icon {
        private final Color color;
        private final int size;
        CalendarIcon(Color color, int size) { this.color = color; this.size = size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            g.translate(x, y);

            int pad = Math.max(2, size / 8);
            int w = size - pad * 2;
            int h = size - pad * 2;
            int topOffset = pad + Math.max(2, h / 5);

            g.setColor(color);
            g.setStroke(new BasicStroke(1.8f));
            g.drawRoundRect(pad, topOffset, w, h - (topOffset - pad), 5, 5);
            g.drawLine(pad + 1, topOffset + Math.max(4, h / 4), pad + w - 1, topOffset + Math.max(4, h / 4));

            int ringY = pad;
            int ringH = Math.max(4, topOffset - pad + 2);
            g.fillRoundRect(pad + w / 4 - 1, ringY, 3, ringH, 2, 2);
            g.fillRoundRect(pad + (w * 3) / 4 - 2, ringY, 3, ringH, 2, 2);

            g.fillOval(pad + w / 3 - 1, topOffset + h / 2, 3, 3);
            g.fillOval(pad + w / 2 - 1, topOffset + h / 2, 3, 3);
            g.fillOval(pad + (w * 2) / 3 - 1, topOffset + h / 2, 3, 3);

            g.dispose();
        }
    }

    private static final class GearIcon implements Icon {
        private final Color color;
        private final int size;
        GearIcon(Color color, int size) { this.color = color; this.size = size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Theme.smooth(g);
            g.translate(x, y);
            double center = size / 2.0, outer = size * 0.46, inner = size * 0.34;
            java.awt.geom.Path2D gear = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < 32; i++) {
                double angle = Math.PI * 2 * i / 32 - Math.PI / 2;
                double radius = (i % 4 == 0 || i % 4 == 1) ? outer : inner;
                double px = center + Math.cos(angle) * radius;
                double py = center + Math.sin(angle) * radius;
                if (i == 0) gear.moveTo(px, py); else gear.lineTo(px, py);
            }
            gear.closePath();
            g.setColor(color);
            g.fill(gear);
            g.setColor(Theme.SIDE);
            g.fillOval((int) (center - size * 0.13), (int) (center - size * 0.13), (int) (size * 0.26), (int) (size * 0.26));
            g.dispose();
        }
    }
}
