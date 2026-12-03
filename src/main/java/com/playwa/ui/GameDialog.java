package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** Dialog modal bertema dark fantasy untuk menggantikan JOptionPane standar. */
final class GameDialog extends JDialog {

    private boolean confirmed;

    private GameDialog(
            Window owner,
            String title,
            Color accent,
            JComponent body,
            String primaryText,
            Color primaryColor,
            String secondaryText,
            boolean showSecondary,
            int dialogWidth,
            int dialogHeight
    ) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        Theme.Card card = new Theme.Card(
                new BorderLayout(0, 14),
                Theme.PANEL2,
                16
        ).stripe(accent);

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        String normalizedTitle = title == null ? "" : title.toLowerCase();

        boolean importantDialog =
                normalizedTitle.contains("keluar dari permainan")
                        || normalizedTitle.contains("ganti nama")
                        || normalizedTitle.contains("reset akun")
                        || normalizedTitle.contains("hapus akun");

        JPanel titleRow = new JPanel(new BorderLayout(10, 0));
        titleRow.setOpaque(false);

        JLabel avatarBadge = new JLabel(CharacterImage.avatar(32));
        avatarBadge.setPreferredSize(new Dimension(32, 32));
        titleRow.add(avatarBadge, BorderLayout.WEST);

        JLabel heading = Theme.label(
                title.toUpperCase(),
                Theme.sans(Font.BOLD, importantDialog ? 18 : 14),
                importantDialog ? Theme.GOLD : accent
        );
        titleRow.add(heading, BorderLayout.CENTER);

        header.add(titleRow, BorderLayout.NORTH);
        header.add(new Theme.Divider(), BorderLayout.SOUTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        if (showSecondary) {
            Theme.Btn cancelBtn = new Theme.Btn(secondaryText, Theme.PANEL);
            cancelBtn.setPreferredSize(new Dimension(135, 42));
            cancelBtn.addActionListener(e -> {
                confirmed = false;
                dispose();
            });
            actions.add(cancelBtn);
        }

        Theme.Btn okBtn = new Theme.Btn(primaryText, primaryColor);
        okBtn.setPreferredSize(new Dimension(165, 42));
        okBtn.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        actions.add(okBtn);
        getRootPane().setDefaultButton(okBtn);

        getRootPane().registerKeyboardAction(
                e -> {
                    confirmed = false;
                    dispose();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);

        setSize(dialogWidth, dialogHeight);
        setMinimumSize(new Dimension(dialogWidth, dialogHeight));
        validate();
        setLocationRelativeTo(owner);
    }

    static boolean confirm(
            Window owner,
            String title,
            String message,
            String confirmLabel,
            Color accent
    ) {
        JTextArea text = createWrappedText(message, Theme.TEXT);

        GameDialog dialog = new GameDialog(
                owner,
                title,
                accent,
                text,
                confirmLabel,
                accent,
                "Batal",
                true,
                510,
                285
        );

        dialog.setVisible(true);
        return dialog.confirmed;
    }

    static String promptText(
            Window owner,
            String title,
            String labelText,
            String initialValue,
            String confirmLabel
    ) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JLabel label = Theme.label(labelText, Theme.BODY, Theme.MUTED);

        JTextField input = new JTextField(
                initialValue == null ? "" : initialValue
        );

        Theme.style(input);
        input.setFont(Theme.sans(Font.PLAIN, 18));
        input.setForeground(Theme.TEXT);
        input.setCaretColor(Theme.GOLD);
        input.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.GOLD_DARK, 1),
                        new EmptyBorder(8, 12, 8, 12)
                )
        );
        input.setPreferredSize(new Dimension(490, 52));
        input.setMinimumSize(new Dimension(490, 52));

        panel.add(label, BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);

        GameDialog dialog = new GameDialog(
                owner,
                title,
                Theme.GOLD,
                panel,
                confirmLabel,
                Theme.GOLD_DARK,
                "Batal",
                true,
                580,
                295
        );

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                input.requestFocusInWindow();
                input.selectAll();
            }
        });

        dialog.setVisible(true);
        return dialog.confirmed ? input.getText().trim() : null;
    }

    static String promptPassword(
            Window owner,
            String title,
            String warning,
            String confirmLabel,
            Color accent
    ) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        JTextArea warnArea = createWrappedText(warning, Theme.TEXT);

        JPanel inputGroup = new JPanel(new BorderLayout(0, 6));
        inputGroup.setOpaque(false);
        inputGroup.add(
                Theme.label(
                        "Masukkan password untuk konfirmasi:",
                        Theme.SMALL,
                        Theme.MUTED
                ),
                BorderLayout.NORTH
        );

        JPasswordField pf = new JPasswordField();
        Theme.style(pf);
        pf.setPreferredSize(new Dimension(420, 42));
        inputGroup.add(pf, BorderLayout.CENTER);

        panel.add(warnArea, BorderLayout.NORTH);
        panel.add(inputGroup, BorderLayout.CENTER);

        GameDialog dialog = new GameDialog(
                owner,
                title,
                accent,
                panel,
                confirmLabel,
                accent,
                "Batal",
                true,
                530,
                365
        );

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                pf.requestFocusInWindow();
            }
        });

        dialog.setVisible(true);
        return dialog.confirmed ? new String(pf.getPassword()) : null;
    }

    /** Input jumlah tanpa batas maksimum (dipakai untuk Beli di pasar). */
    static Integer promptQuantity(
            Window owner,
            String title,
            String labelText
    ) {
        return promptQuantityInternal(owner, title, labelText, null);
    }

    /** Input jumlah dengan batas maksimum (dipakai untuk Jual item yang dimiliki). */
    static Integer promptQuantity(
            Window owner,
            String title,
            String labelText,
            int max
    ) {
        if (max < 1) {
            return null;
        }

        return promptQuantityInternal(
                owner,
                title,
                labelText + " (maks. " + max + ")",
                max
        );
    }

    private static Integer promptQuantityInternal(
            Window owner,
            String title,
            String labelText,
            Integer max
    ) {
        JPanel panel = new JPanel(new BorderLayout(16, 8));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(8, 4, 8, 4));

        JLabel lbl = Theme.label(labelText, Theme.BODY, Theme.TEXT);

        JSpinner spinner = new JSpinner(
                new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1)
        );
        styleDarkSpinner(spinner);

        panel.add(lbl, BorderLayout.CENTER);
        panel.add(spinner, BorderLayout.EAST);

        GameDialog dialog = new GameDialog(
                owner,
                title,
                Theme.GOLD,
                panel,
                "Konfirmasi",
                Theme.GOLD_DARK,
                "Batal",
                true,
                510,
                260
        );

        dialog.setVisible(true);

        if (!dialog.confirmed) {
            return null;
        }

        int chosen;

        try {
            spinner.commitEdit();
            chosen = ((Number) spinner.getValue()).intValue();
        } catch (java.text.ParseException ex) {
            String raw = (
                    (JSpinner.DefaultEditor) spinner.getEditor()
            ).getTextField().getText().trim();

            if (raw.isEmpty()) {
                alert(
                        owner,
                        "Jumlah Tidak Valid",
                        "Masukkan jumlah angka terlebih dahulu.",
                        Theme.HP
                );
                return null;
            }

            try {
                chosen = Integer.parseInt(
                        raw.replaceAll("[^0-9-]", "")
                );
            } catch (NumberFormatException nfe) {
                alert(
                        owner,
                        "Jumlah Tidak Valid",
                        "Format jumlah harus berupa angka bulat.",
                        Theme.HP
                );
                return null;
            }
        }

        if (chosen < 1) {
            alert(
                    owner,
                    "Jumlah Tidak Valid",
                    "Jumlah minimal adalah 1.",
                    Theme.HP
            );
            return null;
        }

        if (max != null && chosen > max) {
            alert(
                    owner,
                    "Jumlah Melebihi Batas",
                    "Jumlah yang dimasukkan (" + chosen
                            + ") melebihi batas maksimum (" + max + ").",
                    Theme.HP
            );
            return null;
        }

        return chosen;
    }

    private static void styleDarkSpinner(JSpinner spinner) {
        spinner.setFont(Theme.BOLD);
        spinner.setBackground(Theme.PANEL);
        spinner.setForeground(Theme.TEXT);
        spinner.setBorder(
                BorderFactory.createLineBorder(Theme.GOLD_DARK)
        );
        spinner.setPreferredSize(new Dimension(130, 42));

        JComponent editor = spinner.getEditor();
        editor.setBackground(Theme.PANEL);
        editor.setForeground(Theme.TEXT);

        if (editor instanceof JSpinner.DefaultEditor defaultEditor) {
            JTextField tf = defaultEditor.getTextField();
            tf.setBackground(Theme.PANEL);
            tf.setForeground(Theme.GOLD);
            tf.setCaretColor(Theme.GOLD);
            tf.setFont(Theme.BOLD);
            tf.setHorizontalAlignment(SwingConstants.CENTER);
            tf.setBorder(new EmptyBorder(4, 8, 4, 8));
        }

        for (Component c : spinner.getComponents()) {
            if (c instanceof JButton btn) {
                btn.setBackground(Theme.PANEL2);
                btn.setForeground(Theme.GOLD);
                btn.setBorder(
                        BorderFactory.createLineBorder(Theme.LINE)
                );
                btn.setFocusPainted(false);
            }
        }
    }

    static void alert(
            Window owner,
            String title,
            String message,
            Color accent
    ) {
        JTextArea text = createWrappedText(message, Theme.TEXT);

        GameDialog dialog = new GameDialog(
                owner,
                title,
                accent,
                text,
                "Mengerti",
                accent,
                "",
                false,
                500,
                275
        );

        dialog.setVisible(true);
    }

    static void openTranscript(
            Window owner,
            String location,
            String metaLine,
            String outcomeLabel,
            Color outcomeColor,
            String combatLog
    ) {
        JPanel container = new JPanel(new BorderLayout(0, 12));
        container.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(
                new BoxLayout(titleBox, BoxLayout.Y_AXIS)
        );

        titleBox.add(
                Theme.label(
                        location,
                        Theme.serif(Font.BOLD, 20),
                        Theme.TEXT
                )
        );
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(
                Theme.label(metaLine, Theme.SMALL, Theme.MUTED)
        );

        header.add(titleBox, BorderLayout.CENTER);
        header.add(
                new Theme.Pill(outcomeLabel, outcomeColor),
                BorderLayout.EAST
        );

        JTextArea transcript = new JTextArea(
                combatLog == null || combatLog.isBlank()
                        ? "Belum ada rincian catatan."
                        : combatLog
        );

        transcript.setEditable(false);
        transcript.setLineWrap(true);
        transcript.setWrapStyleWord(true);
        transcript.setFont(Theme.sans(Font.PLAIN, 14));
        transcript.setForeground(Theme.TEXT);
        transcript.setBackground(Theme.PANEL);
        transcript.setCaretColor(Theme.GOLD);
        transcript.setBorder(new EmptyBorder(12, 14, 12, 14));

        JScrollPane scroll = Theme.scroll(transcript);
        scroll.setBorder(
                BorderFactory.createLineBorder(Theme.LINE)
        );

        SwingUtilities.invokeLater(
                () -> scroll.getViewport().setViewPosition(new Point(0, 0))
        );

        container.add(header, BorderLayout.NORTH);
        container.add(scroll, BorderLayout.CENTER);

        GameDialog dialog = new GameDialog(
                owner,
                "Catatan Jurnal",
                Theme.GOLD,
                container,
                "Tutup",
                Theme.GOLD_DARK,
                "",
                false,
                700,
                510
        );

        dialog.setVisible(true);
    }

    static void openNote(
            Window owner,
            String noteTitle,
            String subtitle,
            List<String> lines
    ) {
        String text = (lines == null || lines.isEmpty())
                ? "Belum ada rincian catatan."
                : String.join("\n", lines);

        openTranscript(
                owner,
                noteTitle,
                subtitle == null ? "" : subtitle,
                "JURNAL",
                Theme.GOLD,
                text
        );
    }

    private static JTextArea createWrappedText(
            String value,
            Color color
    ) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(new EmptyBorder(6, 4, 6, 4));
        area.setFont(Theme.BODY);
        area.setForeground(color);
        return area;
    }
}