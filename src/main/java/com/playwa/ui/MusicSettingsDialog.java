
package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class MusicSettingsDialog extends JDialog {

    MusicSettingsDialog(Window owner) {
        super(owner, "Pengaturan Musik", ModalityType.APPLICATION_MODAL);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(520, 330);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        Theme.Card card = new Theme.Card(
                new BorderLayout(0, 18),
                Theme.PANEL2,
                14
        ).stripe(Theme.GOLD);

        JLabel heading = Theme.label(
                "PENGATURAN MUSIK",
                Theme.serif(Font.BOLD, 23),
                Theme.GOLD
        );

        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.setOpaque(false);
        header.add(heading, BorderLayout.NORTH);
        header.add(new Theme.Divider(), BorderLayout.SOUTH);

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        JCheckBox menuMusic = createCheckbox(
                "Musik Menu Utama",
                "Mengatur backsound halaman login dan lobby.",
                AudioManager.isMenuMusicEnabled()
        );

        JCheckBox battleMusic = createCheckbox(
                "Musik Dungeon dan Pertarungan",
                "Mengatur backsound saat memasuki dungeon dan bertarung.",
                AudioManager.isBattleMusicEnabled()
        );

        menuMusic.addActionListener(e ->
                AudioManager.setMenuMusicEnabled(menuMusic.isSelected())
        );

        battleMusic.addActionListener(e ->
                AudioManager.setBattleMusicEnabled(battleMusic.isSelected())
        );

        options.add(menuMusic);
        options.add(Box.createVerticalStrut(18));
        options.add(battleMusic);

        Theme.Btn close = new Theme.Btn("Selesai", Theme.GOLD_DARK);
        close.setPreferredSize(new Dimension(130, 40));
        close.addActionListener(e -> dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(close);

        card.add(header, BorderLayout.NORTH);
        card.add(options, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);

        setLocationRelativeTo(owner);
    }

    private JCheckBox createCheckbox(
            String title,
            String description,
            boolean selected
    ) {
        JCheckBox checkbox = new JCheckBox(title, selected);

        checkbox.setOpaque(false);
        checkbox.setForeground(Theme.TEXT);
        checkbox.setFont(Theme.sans(Font.BOLD, 15));
        checkbox.setFocusPainted(false);
        checkbox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);

        JLabel titleLabel = Theme.label(
                title,
                Theme.sans(Font.BOLD, 15),
                Theme.TEXT
        );

        JLabel descriptionLabel = Theme.label(
                description,
                Theme.sans(Font.PLAIN, 12),
                Theme.MUTED
        );

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(4));
        textPanel.add(descriptionLabel);

        panel.add(textPanel, BorderLayout.CENTER);
        panel.add(checkbox, BorderLayout.EAST);

        return checkbox;
    }
}
