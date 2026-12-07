package com.playwa.ui;

import com.playwa.model.Player;
import com.playwa.service.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Optional;
import java.util.function.Consumer;

/**
 - Form masuk dan daftar, semuanya rata di tengah.
 */
class AuthPanel extends JPanel {

    private final Services s;
    private final Consumer<Player> onSuccess;

    private boolean registerMode;

    private final JTextField user = new JTextField();
    private final JTextField hero = new JTextField();

    private final JPasswordField pass = new JPasswordField();
    private final JPasswordField confirmPass = new JPasswordField();

    private final JLabel authTitle = Theme.label("", Theme.serif(Font.BOLD, 32), Theme.TEXT);
    private final JLabel subtitle =
            Theme.label("", Theme.BODY, Theme.MUTED);

    private final JLabel error =
            Theme.label(" ", Theme.SMALL, Theme.HP);

    private final JLabel heroLabel =
            Theme.label("Nama karakter", Theme.SMALL, Theme.MUTED);

    private final JLabel confirmLabel =
            Theme.label("Konfirmasi password", Theme.SMALL, Theme.MUTED);

    /** Lebar teks (px asli) untuk label yang boleh turun baris, supaya tidak keluar dari kartu. */
    private static final int WRAP_WIDTH = 300;

    private final JLabel passwordNote = Theme.label(
            wrapHtml("Password 8-72 karakter, wajib berisi huruf kecil, angka, "
                    + "dan simbol titik (.) atau underscore (_). Huruf besar boleh.",
                    WRAP_WIDTH, "left"),
            Theme.sans(Font.PLAIN, 12), Theme.MUTED);

    private final char defaultEcho = pass.getEchoChar();

    private final Theme.Btn submit =
            new Theme.Btn("", new Color(0x8A6420));

    private final Theme.Btn toggle =
            new Theme.Btn("", Theme.PANEL);

    private final Theme.Card card =
            new Theme.Card(new GridBagLayout(), Theme.PANEL, 32);

    private int row;

    AuthPanel(Services s, Consumer<Player> onSuccess) {
        super(new GridBagLayout());

        this.s = s;
        this.onSuccess = onSuccess;

        for (JLabel label : new JLabel[]{authTitle, subtitle, error}) {
            label.setHorizontalAlignment(SwingConstants.CENTER);
        }

        for (JTextField field : new JTextField[]{
                user, hero, pass, confirmPass
        }) {
            Theme.style(field);
            field.setPreferredSize(new Dimension(320, 44));
            field.addActionListener(e -> submit());
        }

        submit.setPreferredSize(new Dimension(320, 48));

        toggle.setForeground(Theme.GOLD);
        toggle.setFont(Theme.SMALL);

        put(new HavenMark(68), 0, GridBagConstraints.NONE);
        put(authTitle, 8, GridBagConstraints.HORIZONTAL);
        put(subtitle, 2, GridBagConstraints.HORIZONTAL);

        put(
                Theme.label("Username", Theme.SMALL, Theme.MUTED),
                22,
                GridBagConstraints.HORIZONTAL
        );

        put(user, 5, GridBagConstraints.HORIZONTAL);

        put(heroLabel, 14, GridBagConstraints.HORIZONTAL);
        put(hero, 5, GridBagConstraints.HORIZONTAL);

        put(
                labelWithReveal(Theme.label("Password", Theme.SMALL, Theme.MUTED), pass),
                14,
                GridBagConstraints.HORIZONTAL
        );

        put(pass, 5, GridBagConstraints.HORIZONTAL);
        put(passwordNote, 6, GridBagConstraints.HORIZONTAL);

        put(labelWithReveal(confirmLabel, confirmPass), 14, GridBagConstraints.HORIZONTAL);
        put(confirmPass, 5, GridBagConstraints.HORIZONTAL);

        error.setPreferredSize(new Dimension(WRAP_WIDTH, 38));
        error.setVerticalAlignment(SwingConstants.TOP);
        put(error, 10, GridBagConstraints.HORIZONTAL);
        put(submit, 6, GridBagConstraints.HORIZONTAL);
        put(toggle, 10, GridBagConstraints.HORIZONTAL);

        card.setBorder(new EmptyBorder(28, 38, 28, 38));

        // Kartu mengikuti lebar & tinggi isi (tidak dipaksa 470x640 lagi) agar tidak kepotong.
        GridBagConstraints cardConstraints = new GridBagConstraints();
        cardConstraints.weightx = 1;
        cardConstraints.fill = GridBagConstraints.HORIZONTAL;
        cardConstraints.anchor = GridBagConstraints.CENTER;
        add(card, cardConstraints);

        submit.addActionListener(e -> submit());

        toggle.addActionListener(e -> {
            registerMode = !registerMode;
            apply();
        });

        apply();
    }

    /** Baris label di kiri dan tombol "Tampilkan/Sembunyikan" di kanan untuk satu kolom password. */
    private JPanel labelWithReveal(JLabel label, JPasswordField field) {
        JToggleButton reveal = new JToggleButton("Tampilkan");
        reveal.setFont(Theme.sans(Font.BOLD, 12));
        reveal.setForeground(Theme.GOLD);
        reveal.setContentAreaFilled(false);
        reveal.setBorderPainted(false);
        reveal.setFocusPainted(false);
        reveal.setFocusable(false);
        reveal.setMargin(new Insets(0, 0, 0, 0));
        reveal.setBorder(new EmptyBorder(0, 8, 0, 0));
        reveal.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reveal.setToolTipText("Tampilkan atau sembunyikan password");
        reveal.setHorizontalAlignment(SwingConstants.RIGHT);
        // Lebar dikunci sesuai teks terpanjang supaya "Sembunyikan" tidak terpotong.
        int revealWidth = reveal.getFontMetrics(reveal.getFont()).stringWidth("Sembunyikan") + 12;
        reveal.setPreferredSize(new Dimension(revealWidth, 24));
        reveal.addActionListener(e -> {
            boolean show = reveal.isSelected();
            field.setEchoChar(show ? (char) 0 : defaultEcho);
            reveal.setText(show ? "Sembunyikan" : "Tampilkan");
        });
        field.putClientProperty("revealButton", reveal);

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(label, BorderLayout.CENTER);
        row.add(reveal, BorderLayout.EAST);
        return row;
    }

    /** Kembalikan password ke mode tersembunyi (dipanggil saat pindah masuk/daftar). */
    private void hidePasswords() {
        for (JPasswordField field : new JPasswordField[]{pass, confirmPass}) {
            field.setEchoChar(defaultEcho);
            if (field.getClientProperty("revealButton") instanceof JToggleButton b) {
                b.setSelected(false);
                b.setText("Tampilkan");
            }
        }
    }

    /**
     * Membungkus teks HTML dengan lebar tertentu dalam piksel asli. Swing mengubah "px" CSS
     * sesuai DPI layar, jadi faktor skalanya diukur dulu supaya lebarnya tepat di layar apa pun.
     */
    private static String wrapHtml(String text, int pixelWidth, String align) {
        JLabel probe = new JLabel("<html><body style='width:100px'>x</body></html>");
        float scale = Math.max(0.5f, probe.getPreferredSize().width / 100f);
        int cssWidth = Math.max(40, Math.round(pixelWidth / scale));
        return "<html><body style='width:" + cssWidth + "px;text-align:" + align + "'>"
                + text + "</body></html>";
    }

    /** Pesan error boleh turun baris, jadi tidak terpotong di tepi kartu. */
    private void showError(String message) {
        error.setText(wrapHtml(
                message.replace("&", "&amp;").replace("<", "&lt;"), WRAP_WIDTH, "center"));
    }

    private void put(Component component, int top, int fill) {
        GridBagConstraints g = new GridBagConstraints();

        g.gridx = 0;
        g.gridy = row++;
        g.weightx = 1;
        g.fill = fill;
        g.anchor = GridBagConstraints.CENTER;
        g.insets = new Insets(top, 0, 0, 0);

        card.add(component, g);
    }

    private void apply() {
        authTitle.setText(registerMode ? "Buat Akun Petualang" : "Selamat Datang");
        subtitle.setText(
                registerMode
                        ? "Ciptakan karakter dan mulai kisahmu"
                        : "Masuk untuk melanjutkan petualanganmu"
        );

        submit.setText(
                registerMode ? "Buat akun" : "Masuk"
        );

        toggle.setText(
                registerMode
                        ? "Sudah punya akun? Masuk"
                        : "Belum punya akun? Daftar"
        );

        heroLabel.setVisible(registerMode);
        hero.setVisible(registerMode);

        confirmLabel.setVisible(registerMode);
        confirmPass.setVisible(registerMode);
        passwordNote.setVisible(registerMode);
        confirmLabel.getParent().setVisible(registerMode);

        hidePasswords();
        error.setText(" ");

        card.revalidate();
        card.repaint();

        revalidate();
        repaint();
    }

    private void submit() {
        try {
            Player p;

            String username = user.getText();
            String password = new String(pass.getPassword());

            if (registerMode) {
                String confirmation =
                        new String(confirmPass.getPassword());

                p = s.auth().register(
                        username,
                        password,
                        confirmation,
                        hero.getText()
                );

            } else {
                Optional<Player> found =
                        s.auth().login(username, password);

                if (found.isEmpty()) {
                    showError("Username atau password salah.");
                    return;
                }

                p = found.get();
            }

            String activeUsername = (p.getUsername() != null && !p.getUsername().isBlank())
                    ? p.getUsername()
                    : username;
            SessionManager.saveSession(activeUsername);
            onSuccess.accept(p);

        } catch (IllegalArgumentException ex) {
            showError(String.valueOf(ex.getMessage()));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setPaint(
                new GradientPaint(
                        0,
                        0,
                        new Color(0x1D2233),
                        0,
                        getHeight(),
                        Theme.BG
                )
        );

        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

}