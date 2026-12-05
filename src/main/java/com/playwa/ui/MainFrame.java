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
import com.playwa.service.SessionManager;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** Jendela utama: panggung Haven dengan gerbang navigasi di bagian bawah. */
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
    private final JPanel navBox = new JPanel();

    public MainFrame(Services s, Player player) {
        this.s = s; this.player = player; toastTimer.setRepeats(false);
        restTimer = new javax.swing.Timer(REST_SECONDS_PER_STAMINA * 1000, e -> restTick());
        setTitle("Play W.A | World Adventure");
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        GameBackground root = new GameBackground(new BorderLayout());
        setContentPane(root);

        pages.setOpaque(false);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(12, 20, 8, 20));
        center.add(pages, BorderLayout.CENTER); center.add(toast, BorderLayout.SOUTH);
        root.add(topBar(), BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(navigationDock(), BorderLayout.SOUTH);

        home = new HomePage(this);
        addPage("Home", welcome, home);
        addPage("Dungeon", Theme.label("Gerbang Dungeon", Theme.TITLE, Theme.TEXT), new DungeonPage(this));
        addPage("Inventory", Theme.label("Tas Petualang", Theme.TITLE, Theme.TEXT), new ItemBrowser(this::inventoryEntries));
        addPage("Shop", Theme.label("Pasar Haven", Theme.TITLE, Theme.TEXT), shopPage());
        addPage("Crafting", Theme.label("Bengkel Perajin", Theme.TITLE, Theme.TEXT), new ItemBrowser(this::craftEntries));
<<<<<<< HEAD
        addPage("Jurnal", Theme.label("Jurnal Petualang", Theme.TITLE, Theme.TEXT), new JournalPage(this::player, s.game()));
        registerPage("Akun", Theme.label("Pengaturan Akun", Theme.TITLE, Theme.TEXT), new AccountPage(this));
=======
        registerPage("Akun", Theme.label("Profil Petualang", Theme.TITLE, Theme.TEXT), new AccountPage(this));
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
        reload(); show("Home");
        AudioManager.playLoop("/audio/lobby.wav");

        SwingUtilities.invokeLater(this::openDailyWeeksDialog);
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

        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setIcon(Theme.icon(navIcon(key), Theme.MUTED, 19));
        button.setIconTextGap(3);
        button.setFont(Theme.sans(Font.BOLD, 15));
        button.setForeground(Theme.TEXT);
        button.setMaximumSize(new Dimension(116, 66));
        button.setPreferredSize(new Dimension(116, 66));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Buka halaman " + key);

        button.addActionListener(e -> show(key));

        nav.put(key, button);

        navBox.add(button);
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
        stats.add(settingsButton);

        bar.add(brand, BorderLayout.WEST);
        bar.add(stats, BorderLayout.EAST);

        return bar;
    }

    private String navLabel(String key) {
        return switch (key) {
            case "Home" -> "Lobby";
            case "Dungeon" -> "Dungeon";
            case "Inventory" -> "Inventory";
            case "Shop" -> "Pasar";
            case "Crafting" -> "Crafting";
<<<<<<< HEAD
            case "Jurnal" -> "Jurnal";
=======
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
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
<<<<<<< HEAD
            case "Jurnal" -> "book";
=======
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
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

<<<<<<< HEAD
        Theme.Card profile = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL, 14).stripe(Theme.GOLD);
        profile.setCursor(new Cursor(Cursor.HAND_CURSOR));
        profile.setToolTipText("Buka Pengaturan Akun");
        profile.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    show("Akun");
                }
            }
        });

        JLabel profileTitle = Theme.label("PETUALANG", Theme.sans(Font.BOLD, 12), Theme.GOLD);
        who.setFont(Theme.serif(Font.BOLD, 19));
        who.setForeground(Theme.TEXT);
        lvl.setFont(Theme.sans(Font.BOLD, 13));
        lvl.setForeground(Theme.MUTED);

        // Di dalam sidebar() dan reload():
        profileAvatar.setIcon(com.playwa.model.ProfileBorder.decorateAvatar(
                CharacterImage.avatar(52),
                player.getEquippedBorder(),
                52
        ));
        profileAvatar.setPreferredSize(new Dimension(52, 52));

        JPanel identity = new JPanel(new BorderLayout(11, 0)); identity.setOpaque(false);
        identity.add(profileAvatar, BorderLayout.WEST);
        JPanel identityText = new JPanel(); identityText.setOpaque(false);
        identityText.setLayout(new BoxLayout(identityText, BoxLayout.Y_AXIS));
        identityText.add(profileTitle); identityText.add(Box.createVerticalStrut(5));
        identityText.add(who); identityText.add(Box.createVerticalStrut(3)); identityText.add(lvl);
        identity.add(identityText, BorderLayout.CENTER);

        expBar.setPreferredSize(new Dimension(170, 10));
        expBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));

        JPanel expPanel = new JPanel(new BorderLayout(0, 7));
        expPanel.setOpaque(false);
        expPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        expPanel.add(expBar, BorderLayout.NORTH);
        expPanel.add(expText, BorderLayout.SOUTH);

        JPanel profileContent = new JPanel();
        profileContent.setOpaque(false);
        profileContent.setLayout(new BoxLayout(profileContent, BoxLayout.Y_AXIS));
        profileContent.add(identity);
        profileContent.add(Box.createVerticalStrut(16));
        profileContent.add(new Theme.Divider());
        profileContent.add(Box.createVerticalStrut(13));
        profileContent.add(Theme.label("PERJALANAN LEVEL", Theme.sans(Font.BOLD, 12), Theme.MUTED));
        profileContent.add(Box.createVerticalStrut(7));
        profileContent.add(expPanel);

        profile.add(profileContent, BorderLayout.CENTER);

        JLabel menuTitle = Theme.label("JELAJAHI DUNIA", Theme.sans(Font.BOLD, 12), Theme.MUTED);
=======
    private JPanel navigationDock() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setOpaque(false);
        shell.setBorder(new EmptyBorder(0, 20, 12, 20));
>>>>>>> 66da6d1 (ngantuk 2.0 :v)

        navBox.removeAll();
        navBox.setOpaque(false);
        navBox.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));

        Theme.Card dock = new Theme.Card(new BorderLayout(14, 0), Theme.SIDE, 9);
        Theme.Card location = new Theme.Card(new BorderLayout(12, 0), new Color(0x151A23), 10);
        location.setPreferredSize(new Dimension(270, 64));
        location.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x665334)),
                new EmptyBorder(5, 10, 5, 12)
        ));

        JPanel regionText = new JPanel();
        regionText.setOpaque(false);
        regionText.setLayout(new BoxLayout(regionText, BoxLayout.Y_AXIS));
        regionText.add(Theme.label("SAFE HAVEN  ·  ZONE 01", Theme.sans(Font.BOLD, 10), Theme.GOLD));
        regionText.add(Box.createVerticalStrut(2));
        regionText.add(Theme.label("Haven Outpost", Theme.serif(Font.BOLD, 18), Theme.TEXT));
        regionText.add(Theme.label("Pos perbatasan", Theme.sans(Font.PLAIN, 12), Theme.MUTED));
        location.add(new RegionSeal(50), BorderLayout.WEST);
        location.add(regionText, BorderLayout.CENTER);
        JPanel safety = new JPanel();
        safety.setOpaque(false);
        safety.setLayout(new BoxLayout(safety, BoxLayout.Y_AXIS));
        safety.add(Box.createVerticalGlue());
        JLabel safeDot = Theme.label("●", Theme.sans(Font.BOLD, 13), Theme.STA);
        safeDot.setAlignmentX(Component.CENTER_ALIGNMENT);
        safety.add(safeDot);
        JLabel safeText = Theme.label("AMAN", Theme.sans(Font.BOLD, 9), Theme.STA);
        safeText.setAlignmentX(Component.CENTER_ALIGNMENT);
        safety.add(safeText);
        safety.add(Box.createVerticalGlue());
        location.add(safety, BorderLayout.EAST);
        dock.add(location, BorderLayout.WEST);
        dock.add(navBox, BorderLayout.CENTER);

        Theme.Btn out = new Theme.Btn("Keluar", Theme.RED);
        out.setIcon(Theme.icon("account", Theme.TEXT, 17));
        out.setIconTextGap(7);
        out.setPreferredSize(new Dimension(110, 46));
        out.addActionListener(e -> {
            boolean confirmed = GameDialog.confirm(
                    this,
                    "Keluar dari Permainan",
                    "Apakah kamu yakin ingin keluar dari permainan dan kembali ke layar masuk?",
                    "Keluar",
                    Theme.RED
            );
            if (confirmed) signOut();
        });
        dock.add(out, BorderLayout.EAST);
        shell.add(dock, BorderLayout.CENTER);
        return shell;
    }

    /** Medali peta Haven untuk menandai lokasi aman pada dock navigasi. */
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
<<<<<<< HEAD
        // Di dalam sidebar() dan reload():
        profileAvatar.setIcon(com.playwa.model.ProfileBorder.decorateAvatar(
                CharacterImage.avatar(52),
                player.getEquippedBorder(),
                52
        ));
        updateBars(); who.setText(player.getName()); lvl.setText("Level " + player.getLevel());
        expBar.set(player.getExp(), player.expToNextLevel()); expText.setText("EXP " + player.getExp() + " / " + player.expToNextLevel());
=======
        profileAvatar.setIcon(ProfileBorder.decorateAvatar(
                CharacterImage.avatar(38), player.getEquippedBorder(), 38
        ));
        updateBars();
        String playerName = player.getName();
        who.setText(playerName.length() > 12 ? playerName.substring(0, 11) + "…" : playerName);
        who.setToolTipText(playerName);
        lvl.setText("LEVEL " + player.getLevel());
>>>>>>> 66da6d1 (ngantuk 2.0 :v)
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
