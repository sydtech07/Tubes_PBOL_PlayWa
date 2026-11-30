package com.playwa.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.OptionalInt;
import java.util.function.IntFunction;

/** Dialog input jumlah untuk Beli, Jual, dan Craft dengan pratinjau total dan tombol cepat. */
public class QuantityDialog extends JDialog {
    private final JTextField qtyField = new JTextField("1");
    private final JLabel previewLabel = Theme.label(" ", Theme.BOLD, Theme.GOLD);
    private final JLabel errorLabel = Theme.label(" ", Theme.SMALL, Theme.HP);
    private final Theme.Btn confirmBtn;
    private final int maxQty;
    private final IntFunction<String> previewBuilder;
    private Integer result;

    private QuantityDialog(Frame owner, String title, String itemName, String subtitle,
                           int maxQty, String confirmText, IntFunction<String> previewBuilder) {
        super(owner, title, true);
        this.maxQty = Math.max(1, maxQty);
        this.previewBuilder = previewBuilder;
        this.confirmBtn = new Theme.Btn(confirmText, new Color(0x8A6420));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        Theme.Card card = new Theme.Card(new BorderLayout(0, 14), Theme.PANEL, 22).stripe(Theme.GOLD);
        card.setPreferredSize(new Dimension(430, 300));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.label(title.toUpperCase(), Theme.SMALL, Theme.GOLD));
        head.add(Box.createVerticalStrut(4));
        head.add(Theme.label(itemName, Theme.H2, Theme.TEXT));
        head.add(Box.createVerticalStrut(4));
        head.add(Theme.label(subtitle, Theme.SMALL, Theme.MUTED));

        JPanel inputArea = new JPanel();
        inputArea.setOpaque(false);
        inputArea.setLayout(new BoxLayout(inputArea, BoxLayout.Y_AXIS));

        JLabel qtyCaption = Theme.label("Masukkan jumlah (1 - " + this.maxQty + "):", Theme.SMALL, Theme.MUTED);
        qtyCaption.setAlignmentX(Component.LEFT_ALIGNMENT);

        Theme.style(qtyField);
        qtyField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        qtyField.setPreferredSize(new Dimension(350, 40));
        qtyField.setAlignmentX(Component.LEFT_ALIGNMENT);
        qtyField.addActionListener(e -> submit());

        JPanel presets = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        presets.setOpaque(false);
        presets.setAlignmentX(Component.LEFT_ALIGNMENT);
        presets.add(presetBtn("x1", 1, true));
        presets.add(presetBtn("x5", 5, this.maxQty >= 5));
        presets.add(presetBtn("x10", 10, this.maxQty >= 10));
        presets.add(presetBtn("Maks (" + this.maxQty + ")", this.maxQty, true));

        previewLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        inputArea.add(qtyCaption);
        inputArea.add(Box.createVerticalStrut(6));
        inputArea.add(qtyField);
        inputArea.add(Box.createVerticalStrut(10));
        inputArea.add(presets);
        inputArea.add(Box.createVerticalStrut(12));
        inputArea.add(previewLabel);
        inputArea.add(Box.createVerticalStrut(4));
        inputArea.add(errorLabel);

        Theme.Btn cancelBtn = new Theme.Btn("Batal", Theme.PANEL2);
        cancelBtn.addActionListener(e -> dispose());
        confirmBtn.addActionListener(e -> submit());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(cancelBtn);
        actions.add(confirmBtn);

        card.add(head, BorderLayout.NORTH);
        card.add(inputArea, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.add(card, BorderLayout.CENTER);
        setContentPane(root);

        qtyField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { validateAndPreview(); }
            @Override public void removeUpdate(DocumentEvent e) { validateAndPreview(); }
            @Override public void changedUpdate(DocumentEvent e) { validateAndPreview(); }
        });

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        validateAndPreview();
        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> {
            qtyField.requestFocusInWindow();
            qtyField.selectAll();
        });
    }

    private Theme.Btn presetBtn(String text, int value, boolean enabled) {
        Theme.Btn btn = new Theme.Btn(text, Theme.PANEL2);
        btn.setFont(Theme.SMALL);
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        btn.setEnabled(enabled);
        btn.addActionListener(e -> {
            qtyField.setText(String.valueOf(value));
            qtyField.requestFocusInWindow();
        });
        return btn;
    }

    private Integer validateAndPreview() {
        String raw = qtyField.getText().trim();
        if (raw.isEmpty()) {
            previewLabel.setText(" ");
            errorLabel.setText("Jumlah tidak boleh kosong.");
            confirmBtn.setEnabled(false);
            return null;
        }
        try {
            long val = Long.parseLong(raw);
            if (val <= 0) {
                previewLabel.setText(" ");
                errorLabel.setText("Jumlah harus minimal 1.");
                confirmBtn.setEnabled(false);
                return null;
            }
            if (val > maxQty) {
                previewLabel.setText(" ");
                errorLabel.setText("Maksimal yang tersedia saat ini: " + maxQty + ".");
                confirmBtn.setEnabled(false);
                return null;
            }
            int qty = (int) val;
            previewLabel.setText(previewBuilder.apply(qty));
            errorLabel.setText(" ");
            confirmBtn.setEnabled(true);
            return qty;
        } catch (NumberFormatException ex) {
            previewLabel.setText(" ");
            errorLabel.setText("Masukkan angka bulat yang valid.");
            confirmBtn.setEnabled(false);
            return null;
        }
    }

    private void submit() {
        Integer parsed = validateAndPreview();
        if (parsed == null) return;
        result = parsed;
        dispose();
    }

    public static OptionalInt ask(Frame owner, String title, String itemName, String subtitle,
                                    int maxQty, String confirmText, IntFunction<String> previewBuilder) {
        QuantityDialog dialog = new QuantityDialog(owner, title, itemName, subtitle, maxQty, confirmText, previewBuilder);
        dialog.setVisible(true);
        return dialog.result == null ? OptionalInt.empty() : OptionalInt.of(dialog.result);
    }
}
