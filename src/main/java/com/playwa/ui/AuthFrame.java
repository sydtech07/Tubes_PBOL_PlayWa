package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class AuthFrame extends JFrame {

    private final JLabel heroShowcase = new JLabel();
    private final JPanel leftStage = new JPanel(new BorderLayout(0, 12));
    private final JPanel container = new JPanel(new GridBagLayout());
    private final AuthPanel authPanel;
    private final Theme.Card authCard;
    private final JScrollPane authScroll;

    public AuthFrame(Services s) {
        setTitle("Play W.A | World Adventure");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        AudioManager.playLoop("/audio/lobby.wav");

        setResizable(true);

        GameBackground root = new GameBackground(new BorderLayout());
        root.setBorder(new EmptyBorder(16, 22, 18, 22));
        root.add(buildTopBanner(), BorderLayout.NORTH);

        this.authPanel = new AuthPanel(s, p -> {
            MainFrame mainFrame = new MainFrame(s, p);
            mainFrame.setLocationRelativeTo(null);
            mainFrame.setVisible(true);
            dispose();
        });
        this.authPanel.setOpaque(false);
        compactSpacing(this.authPanel);

        this.authCard = new Theme.Card(new BorderLayout(), new Color(0x141926), 18);
        this.authCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x6F5A35)),
                new EmptyBorder(10, 14, 10, 14)
        ));
        this.authCard.add(this.authPanel, BorderLayout.CENTER);
        this.authCard.setMinimumSize(new Dimension(460, 500));
        this.authScroll = Theme.scroll(this.authCard);
        this.authScroll.setBorder(null);
        this.authScroll.setMinimumSize(new Dimension(0, 0));
        this.authScroll.getVerticalScrollBar().setUnitIncrement(18);

        leftStage.setOpaque(false);
        leftStage.add(buildHeroStageCard(), BorderLayout.CENTER);
        leftStage.add(buildFeatureStrip(), BorderLayout.SOUTH);

        container.setOpaque(false);
        rebuildLayout(getWidth());

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                rebuildLayout(getWidth());
            }
        });

        root.add(container, BorderLayout.CENTER);

        setContentPane(root);
        WindowSizing.initialize(this, null, 1280, 800, 760, 560);
    }

    /** Memadatkan jarak antar komponen di AuthPanel agar form Register muat tanpa scrollbar. */
    private void compactSpacing(Container root) {
        for (Component comp : root.getComponents()) {
            if (comp instanceof Box.Filler filler) {
                Dimension pref = filler.getPreferredSize();
                if (pref.height > 10) {
                    int newH = Math.max(6, pref.height / 2);
                    filler.changeShape(filler.getMinimumSize(), new Dimension(pref.width, newH), filler.getMaximumSize());
                }
            } else if (comp instanceof JTextField field) {
                Dimension pref = field.getPreferredSize();
                if (pref.height > 36) {
                    field.setPreferredSize(new Dimension(pref.width, 42));
                    field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
                }
            } else if (comp instanceof AbstractButton btn) {
                Dimension pref = btn.getPreferredSize();
                if (pref.height > 40) {
                    btn.setPreferredSize(new Dimension(pref.width, 44));
                    btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
                }
            }
            if (comp instanceof Container child) {
                compactSpacing(child);
            }
        }
    }

    private JPanel buildTopBanner() {
        JPanel banner = new JPanel(new BorderLayout(16, 0));
        banner.setOpaque(false);
        banner.setBorder(new EmptyBorder(0, 4, 10, 4));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.add(new HavenMark(48), BorderLayout.WEST);
        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        JLabel title = Theme.label("PLAY W.A", Theme.serif(Font.BOLD, 32), Theme.GOLD);
        JLabel subtitle = Theme.label(
                "WORLD ADVENTURE  •  HAVEN FRONTIER",
                Theme.sans(Font.BOLD, 12),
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
        Theme.Card stageCard = new Theme.Card(new BorderLayout(0, 8), new Color(0x141926), 18);
        stageCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                new EmptyBorder(16, 20, 14, 20)
        ));

        JLabel tag = Theme.label("PETUALANGAN MENANTIMU", Theme.sans(Font.BOLD, 12), Theme.GOLD);
        JLabel headline = Theme.label("Jelajahi Dungeon & Taklukkan Monster", Theme.serif(Font.BOLD, 26), Theme.TEXT);
        JLabel caption = Theme.label(
                "Masuk ke akun petualangmu atau buat karakter baru untuk berburu, meracik perlengkapan, dan menaklukkan lantai dungeon.",
                Theme.BODY,
                Theme.MUTED
        );

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(tag);
        header.add(Box.createVerticalStrut(4));
        header.add(headline);
        header.add(Box.createVerticalStrut(5));
        header.add(caption);

        heroShowcase.setHorizontalAlignment(SwingConstants.CENTER);
        heroShowcase.setVerticalAlignment(SwingConstants.CENTER);
        CharacterImage.attachAnimated(heroShowcase, CharacterImage.Pose.IDLE, 195, 245);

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
        strip.setPreferredSize(new Dimension(0, 74));
        strip.setMinimumSize(new Dimension(0, 72));

        strip.add(miniHighlight("DUNGEON", "Lantai & Boss", Theme.GOLD));
        strip.add(miniHighlight("CRAFTING", "Senjata & Item", Theme.STA));
        strip.add(miniHighlight("PROFIL", "Avatar & Border", Theme.SUCCESS));
        return strip;
    }

    private JPanel miniHighlight(String title, String desc, Color accent) {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 4), new Color(0x171D2C), 12);
        card.setBorder(new EmptyBorder(10, 12, 10, 12));
        card.add(Theme.label(title, Theme.sans(Font.BOLD, 12), accent), BorderLayout.NORTH);
        card.add(Theme.label(desc, Theme.SMALL, Theme.TEXT), BorderLayout.CENTER);
        return card;
    }

    private void rebuildLayout(int width) {
        container.removeAll();
        boolean compact = width < 1060;

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(4, 6, 4, 6);

        if (compact) {
            leftStage.setVisible(false);
            CharacterImage.attachAnimated(heroShowcase, CharacterImage.Pose.IDLE, 100, 125);
            gbc.gridx = 0; gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            container.add(authScroll, gbc);
        } else {
            leftStage.setVisible(true);
            CharacterImage.attachAnimated(heroShowcase, CharacterImage.Pose.IDLE, 195, 245);
            gbc.gridy = 0;
            gbc.weighty = 1.0;

            gbc.gridx = 0;
            gbc.weightx = 0.54;
            container.add(leftStage, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.46;
            container.add(authScroll, gbc);
        }

        container.revalidate();
        container.repaint();
    }
}
