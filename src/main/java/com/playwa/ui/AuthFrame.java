package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class AuthFrame extends JFrame {

    private static final int AUTH_CARD_WIDTH = 382;

    private final JLabel heroShowcase = new JLabel();
    private final JPanel leftStage = new JPanel(new BorderLayout(0, 10));
    private final JPanel container = new JPanel(new GridBagLayout());
    private final AuthPanel authPanel;
    private final Theme.Card authCard;
    private final JScrollPane authScroll;
    private boolean lastCompactState = false;
    private boolean layoutInitialized = false;

    public AuthFrame(Services s) {
        setTitle("Play W.A | World Adventure");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        AudioManager.playLoop("/audio/lobby.wav");

        setResizable(true);

        GameBackground root = new GameBackground(new BorderLayout());
        root.setBorder(new EmptyBorder(10, 18, 12, 18));
        root.add(buildTopBanner(), BorderLayout.NORTH);

        this.authPanel = new AuthPanel(s, p -> {
            MainFrame mainFrame = new MainFrame(s, p);
            mainFrame.setLocationRelativeTo(null);
            mainFrame.setVisible(true);
            dispose();
        });
        this.authPanel.setOpaque(false);
        compactSpacing(this.authPanel);

        // Lebar tetap, tinggi mengikuti isi form (mode daftar lebih tinggi dari mode masuk).
        this.authCard = new Theme.Card(new BorderLayout(), new Color(0x141926), 18) {
            @Override public Dimension getPreferredSize() {
                return new Dimension(AUTH_CARD_WIDTH, super.getPreferredSize().height);
            }
        };
        this.authCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x6F5A35)),
                new EmptyBorder(6, 12, 8, 12)
        ));
        this.authCard.add(this.authPanel, BorderLayout.CENTER);
        this.authCard.setMinimumSize(new Dimension(330, 0));
        this.authCard.setMaximumSize(new Dimension(AUTH_CARD_WIDTH, Integer.MAX_VALUE));

        this.authScroll = Theme.scroll(this.authCard);
        this.authScroll.setBorder(null);
        this.authScroll.setOpaque(false);
        this.authScroll.getViewport().setOpaque(false);
        this.authScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        this.authScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        this.authScroll.setMinimumSize(new Dimension(340, 0));
        this.authScroll.setPreferredSize(new Dimension(AUTH_CARD_WIDTH + 8, 0));
        this.authScroll.setMaximumSize(new Dimension(AUTH_CARD_WIDTH + 8, Integer.MAX_VALUE));
        this.authScroll.getVerticalScrollBar().setUnitIncrement(18);
        SmoothScroll.apply(this.authScroll);

        leftStage.setOpaque(false);
        leftStage.setMinimumSize(new Dimension(420, 0));
        leftStage.add(buildHeroStageCard(), BorderLayout.CENTER);
        leftStage.add(buildFeatureStrip(), BorderLayout.SOUTH);

        container.setOpaque(false);
        rebuildLayout(1280);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                rebuildLayout(getWidth());
            }
        });

        root.add(container, BorderLayout.CENTER);

        setContentPane(root);
        WindowSizing.initialize(this, null, 1280, 800, 760, 560);
        SwingUtilities.invokeLater(() -> rebuildLayout(getWidth()));
    }

    /** Memadatkan padding dan spasi vertikal tanpa memotong teks di dalam kolom input. */
    private void compactSpacing(Container root) {
        if (root instanceof JComponent jc && !(root instanceof JTextField) && jc.getBorder() instanceof EmptyBorder eb) {
            Insets in = eb.getBorderInsets();
            jc.setBorder(new EmptyBorder(
                    Math.min(in.top, 8),
                    Math.min(in.left, 12),
                    Math.min(in.bottom, 8),
                    Math.min(in.right, 12)
            ));
        }

        for (Component comp : root.getComponents()) {
            if (comp instanceof Box.Filler filler) {
                Dimension pref = filler.getPreferredSize();
                if (pref.height > 4) {
                    int newH = Math.max(2, (int) Math.round(pref.height * 0.28));
                    filler.changeShape(
                            new Dimension(filler.getMinimumSize().width, newH),
                            new Dimension(pref.width, newH),
                            new Dimension(filler.getMaximumSize().width, newH)
                    );
                }
            } else if (comp instanceof JTextField field) {
                adjustTextFieldPadding(field);
                Dimension pref = field.getPreferredSize();
                field.setPreferredSize(new Dimension(pref.width, 36));
                field.setMinimumSize(new Dimension(0, 36));
                field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            } else if (comp instanceof AbstractButton btn) {
                Dimension pref = btn.getPreferredSize();
                int targetH = pref.height >= 36 ? 36 : 26;
                btn.setPreferredSize(new Dimension(pref.width, targetH));
                btn.setMinimumSize(new Dimension(0, targetH));
                btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, targetH));
            } else if (comp instanceof JLabel lbl) {
                Font f = lbl.getFont();
                if (f != null && f.getSize() >= 24) {
                    lbl.setFont(f.deriveFont(21f));
                }
            }
            if (comp instanceof Container child) {
                compactSpacing(child);
            }
        }
    }

    /** Mengurangi padding vertikal internal JTextField/JPasswordField agar teks tidak terpotong. */
    private void adjustTextFieldPadding(JTextField field) {
        Border current = field.getBorder();
        if (current instanceof CompoundBorder cb) {
            field.setBorder(BorderFactory.createCompoundBorder(
                    cb.getOutsideBorder(),
                    new EmptyBorder(4, 10, 4, 10)
            ));
        } else {
            field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.LINE),
                    new EmptyBorder(4, 10, 4, 10)
            ));
        }
    }

    private JPanel buildTopBanner() {
        JPanel banner = new JPanel(new BorderLayout(16, 0));
        banner.setOpaque(false);
        banner.setBorder(new EmptyBorder(0, 4, 6, 4));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.add(new HavenMark(42), BorderLayout.WEST);
        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        JLabel title = Theme.label("PLAY W.A", Theme.serif(Font.BOLD, 26), Theme.GOLD);
        JLabel subtitle = Theme.label(
                "WORLD ADVENTURE  •  HAVEN FRONTIER",
                Theme.sans(Font.BOLD, 11),
                Theme.MUTED
        );
        brandBox.add(title);
        brandBox.add(Box.createVerticalStrut(2));
        brandBox.add(subtitle);
        brand.add(brandBox, BorderLayout.CENTER);

        Theme.Pill statusPill = new Theme.Pill("LOBBY UTAMA", Theme.GOLD);

        banner.add(brand, BorderLayout.WEST);
        banner.add(statusPill, BorderLayout.EAST);
        return banner;
    }

    private JPanel buildHeroStageCard() {
        Theme.Card stageCard = new Theme.Card(new BorderLayout(0, 6), new Color(0x141926), 18);
        stageCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                new EmptyBorder(14, 18, 12, 18)
        ));
        stageCard.setMinimumSize(new Dimension(380, 0));

        JLabel tag = Theme.label("PETUALANGAN MENANTIMU", Theme.sans(Font.BOLD, 11), Theme.GOLD);
        JLabel headline = Theme.label(
                "<html><body style='width:100%'>Jelajahi Dungeon &amp; Taklukkan Monster</body></html>",
                Theme.serif(Font.BOLD, 24),
                Theme.TEXT
        );
        JLabel caption = Theme.label(
                "<html><body style='width:100%'>Masuk ke akun petualangmu atau buat karakter baru untuk berburu, meracik perlengkapan, dan menaklukkan lantai dungeon.</body></html>",
                Theme.BODY,
                Theme.MUTED
        );

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        JPanel topText = new JPanel();
        topText.setOpaque(false);
        topText.setLayout(new BoxLayout(topText, BoxLayout.Y_AXIS));
        topText.add(tag);
        topText.add(Box.createVerticalStrut(3));
        topText.add(headline);
        header.add(topText, BorderLayout.NORTH);
        header.add(caption, BorderLayout.CENTER);

        heroShowcase.setHorizontalAlignment(SwingConstants.CENTER);
        heroShowcase.setVerticalAlignment(SwingConstants.CENTER);
        CharacterImage.attachAnimated(heroShowcase, CharacterImage.Pose.IDLE, 175, 220);

        JPanel spriteWrap = new JPanel(new BorderLayout());
        spriteWrap.setOpaque(false);
        spriteWrap.add(heroShowcase, BorderLayout.CENTER);

        stageCard.add(header, BorderLayout.NORTH);
        stageCard.add(spriteWrap, BorderLayout.CENTER);
        return stageCard;
    }

    private JPanel buildFeatureStrip() {
        JPanel strip = new JPanel(new GridLayout(1, 3, 10, 0));
        strip.setOpaque(false);
        strip.setPreferredSize(new Dimension(0, 62));
        strip.setMinimumSize(new Dimension(0, 58));

        strip.add(miniHighlight("DUNGEON", "Lantai & Boss", Theme.GOLD));
        strip.add(miniHighlight("CRAFTING", "Senjata & Item", Theme.STA));
        strip.add(miniHighlight("PROFIL", "Avatar & Border", Theme.SUCCESS));
        return strip;
    }

    private JPanel miniHighlight(String title, String desc, Color accent) {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 3), new Color(0x171D2C), 12);
        card.setBorder(new EmptyBorder(8, 12, 8, 12));
        card.add(Theme.label(title, Theme.sans(Font.BOLD, 11), accent), BorderLayout.NORTH);
        card.add(Theme.label(desc, Theme.SMALL, Theme.TEXT), BorderLayout.CENTER);
        return card;
    }

    private void rebuildLayout(int width) {
        if (width <= 0) return;
        boolean compact = width < 960;
        if (layoutInitialized && compact == lastCompactState) {
            return;
        }
        layoutInitialized = true;
        lastCompactState = compact;

        container.removeAll();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 6, 2, 6);

        if (compact) {
            leftStage.setVisible(false);
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.VERTICAL;
            gbc.anchor = GridBagConstraints.CENTER;
            container.add(authScroll, gbc);
        } else {
            leftStage.setVisible(true);
            int spriteH = width < 1360 ? 185 : 225;
            int spriteW = Math.round(spriteH * 0.78f);
            CharacterImage.attachAnimated(heroShowcase, CharacterImage.Pose.IDLE, spriteW, spriteH);

            gbc.gridy = 0;
            gbc.weighty = 1.0;

            gbc.gridx = 0;
            gbc.weightx = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            container.add(leftStage, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.0;
            gbc.fill = GridBagConstraints.VERTICAL;
            gbc.anchor = GridBagConstraints.EAST;
            container.add(authScroll, gbc);
        }

        container.revalidate();
        container.repaint();
    }
}