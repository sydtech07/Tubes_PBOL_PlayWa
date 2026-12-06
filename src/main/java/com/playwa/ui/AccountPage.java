package com.playwa.ui;

import com.playwa.model.Player;
import com.playwa.model.ProfileBorder;
import com.playwa.service.AccountService;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/** Halaman akun: info, border profil, ganti nama (berbayar), reset, dan hapus akun. */
class AccountPage extends JPanel implements Page {
    interface Host {
        Player player();
        Services services();
        void reload();
        void toast(String message);
        void signOut();
    }

    private final Host host;
    private final JLabel profilePhoto = new JLabel();
    private final JLabel username = value(), hero = value(), level = value(), gold = value();
    private final JTextField newName = new JTextField();
    private final Theme.Btn renameBtn = new Theme.Btn("Ganti nama (" + AccountService.RENAME_COST + " gold)", new Color(0x7A5A1E));
    private final JPanel borderGrid = new JPanel(new GridLayout(0, 5, 10, 10));
    private JPanel summaryGrid;

    AccountPage(Host host) {
        super(new BorderLayout()); this.host = host; setOpaque(false);

        JPanel column = new JPanel(); column.setOpaque(false); column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(infoCard()); column.add(Box.createVerticalStrut(16));
        column.add(borderCard()); column.add(Box.createVerticalStrut(16));
        column.add(renameCard()); column.add(Box.createVerticalStrut(16));
        column.add(dangerCard());

        JPanel body = new Theme.ScrollBody(new BorderLayout());
        body.add(column, BorderLayout.NORTH);
        add(Theme.scroll(body), BorderLayout.CENTER);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { adaptColumns(); }
        });
        SwingUtilities.invokeLater(this::adaptColumns);
    }

    private void adaptColumns() {
        int width = getWidth();
        if (width <= 0) return;
        int summaryColumns = width < 900 ? 2 : 4;
        if (summaryGrid != null) {
            int rows = summaryColumns == 2 ? 2 : 1;
            if (((GridLayout) summaryGrid.getLayout()).getColumns() != summaryColumns) {
                summaryGrid.setLayout(new GridLayout(rows, summaryColumns, 10, 10));
                summaryGrid.revalidate();
            }
        }
        int borderColumns = width < 850 ? 2 : width < 1280 ? 3 : 5;
        if (((GridLayout) borderGrid.getLayout()).getColumns() != borderColumns) {
            borderGrid.setLayout(new GridLayout(0, borderColumns, 10, 10));
            borderGrid.revalidate();
        }
    }

    private static JLabel value() { return Theme.label(" ", Theme.serif(Font.BOLD, 19), Theme.TEXT); }

    private Theme.Card box(String caption, JLabel value) {
        Theme.Card c = new Theme.Card(new BorderLayout(0, 3), Theme.PANEL2, 12);
        c.add(Theme.label(caption, Theme.SMALL, Theme.MUTED), BorderLayout.NORTH); c.add(value, BorderLayout.CENTER);
        return c;
    }

    private Theme.Card infoCard() {
        Theme.Card card = new Theme.Card(new BorderLayout(14, 12), Theme.PANEL, 16);
        profilePhoto.setIcon(CharacterImage.avatar(72));
        profilePhoto.setPreferredSize(new Dimension(72, 72));

        summaryGrid = new JPanel(new GridLayout(1, 4, 10, 0)); summaryGrid.setOpaque(false);
        summaryGrid.add(box("Username", username)); summaryGrid.add(box("Nama karakter", hero)); summaryGrid.add(box("Level", level)); summaryGrid.add(box("Gold", gold));

        card.add(Theme.label("Informasi Akun", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        card.add(profilePhoto, BorderLayout.WEST);
        card.add(summaryGrid, BorderLayout.CENTER);
        return card;
    }

    private Theme.Card borderCard() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 12), Theme.PANEL, 16);
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);

        Theme.Btn unequipBtn = new Theme.Btn("Lepas Border", Theme.PANEL2);
        unequipBtn.addActionListener(e -> {
            Player p = host.player();
            if (p.getEquippedBorder() == null) {
                host.toast("Tidak ada border yang sedang dipasang.");
                return;
            }
            p.equipBorder(null);
            host.services().players().save(p);
            host.reload();
            host.toast("Border profil dilepas.");
        });

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.add(Theme.label("Koleksi Border Foto Profil", Theme.H2, Theme.TEXT), BorderLayout.WEST);
        headerRow.add(unequipBtn, BorderLayout.EAST);

        top.add(headerRow, BorderLayout.NORTH);
        top.add(Theme.label("Dapatkan border eksklusif dari hadiah Dungeon, Petualangan, atau Daily Weeks.", Theme.BODY, Theme.MUTED), BorderLayout.SOUTH);

        borderGrid.setOpaque(false);
        card.add(top, BorderLayout.NORTH);
        card.add(borderGrid, BorderLayout.CENTER);
        return card;
    }

    private void rebuildBorderGrid(Player p) {
        borderGrid.removeAll();
        String equipped = p.getEquippedBorder();

        for (ProfileBorder border : ProfileBorder.values()) {
            boolean unlocked = p.hasBorder(border.getId());
            boolean isEquipped = border.getId().equalsIgnoreCase(equipped);

            Theme.Card item = new Theme.Card(new BorderLayout(0, 6), Theme.PANEL2, 12);

            JLabel preview = new JLabel(border.previewIcon(64), SwingConstants.CENTER);
            preview.setPreferredSize(new Dimension(68, 68));

            JLabel title = Theme.label(border.getDisplayName(), Theme.BOLD, unlocked ? Theme.TEXT : Theme.MUTED);
            title.setHorizontalAlignment(SwingConstants.CENTER);

            JLabel source = Theme.label(
                    "<html><center>" + (unlocked ? "Terbuka" : "🔒 " + border.getUnlockSource()) + "</center></html>",
                    Theme.SMALL,
                    unlocked ? Theme.GOLD : Theme.MUTED
            );
            source.setHorizontalAlignment(SwingConstants.CENTER);

            JPanel center = new JPanel();
            center.setOpaque(false);
            center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
            preview.setAlignmentX(Component.CENTER_ALIGNMENT);
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            source.setAlignmentX(Component.CENTER_ALIGNMENT);
            center.add(preview);
            center.add(Box.createVerticalStrut(4));
            center.add(title);
            center.add(Box.createVerticalStrut(2));
            center.add(source);

            String btnLabel = isEquipped ? "Terpasang" : (unlocked ? "Pakai" : "Terkunci");
            Color btnColor = isEquipped ? Theme.GOLD_DARK : (unlocked ? new Color(0x3A4160) : Theme.SIDE);
            Theme.Btn actionBtn = new Theme.Btn(btnLabel, btnColor);
            actionBtn.setEnabled(unlocked && !isEquipped);
            actionBtn.setToolTipText(unlocked ? "Pasang border " + border.getDisplayName() : "Terkunci: " + border.getUnlockSource());

            actionBtn.addActionListener(e -> {
                if (!p.hasBorder(border.getId())) {
                    host.toast("Border ini masih terkunci! (" + border.getUnlockSource() + ")");
                    return;
                }
                p.equipBorder(border.getId());
                host.services().players().save(p);
                host.reload();
                host.toast("Border \"" + border.getDisplayName() + "\" berhasil dipasang!");
            });

            item.add(center, BorderLayout.CENTER);
            item.add(actionBtn, BorderLayout.SOUTH);
            borderGrid.add(item);
        }

        borderGrid.revalidate();
        borderGrid.repaint();
    }

    private Theme.Card renameCard() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL, 16);
        JLabel note = Theme.label("<html>Mengganti nama karakter dikenai biaya <b>" + AccountService.RENAME_COST
                + " gold</b>. Nama 3-20 karakter.</html>", Theme.BODY, Theme.MUTED);
        Theme.style(newName); newName.setPreferredSize(new Dimension(260, 40));
        newName.addActionListener(e -> rename());
        renameBtn.addActionListener(e -> rename());
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); row.setOpaque(false);
        row.add(newName); row.add(Box.createHorizontalStrut(10)); row.add(renameBtn);
        JPanel top = new JPanel(new BorderLayout(0, 6)); top.setOpaque(false);
        top.add(Theme.label("Ganti Nama", Theme.H2, Theme.TEXT), BorderLayout.NORTH); top.add(note, BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH); card.add(row, BorderLayout.CENTER);
        return card;
    }

    private Theme.Card dangerCard() {
        Theme.Card card = new Theme.Card(new BorderLayout(0, 12), Theme.PANEL, 16);
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0)); row.setOpaque(false);
        row.add(action("Reset akun", "Level, gold, equipment, dan seluruh inventori kembali ke awal. Nama dan password tetap.",
                "Reset akun", new Color(0x7A5A1E), this::reset));
        row.add(action("Hapus akun", "Akun dan semua datanya dihapus permanen. Tidak bisa dikembalikan.",
                "Hapus akun", new Color(0x8A2A32), this::delete));
        card.add(Theme.label("Zona Berbahaya", Theme.H2, Theme.HP), BorderLayout.NORTH); card.add(row, BorderLayout.CENTER);
        return card;
    }

    private Theme.Card action(String title, String desc, String button, Color color, Runnable r) {
        Theme.Card c = new Theme.Card(new BorderLayout(0, 10), Theme.PANEL2, 14);
        Theme.Btn b = new Theme.Btn(button, color); b.addActionListener(e -> r.run());
        c.add(Theme.label(title, Theme.BOLD, Theme.TEXT), BorderLayout.NORTH);
        c.add(Theme.label("<html><body style='width:230px'>" + desc + "</body></html>", Theme.SMALL, Theme.MUTED), BorderLayout.CENTER);
        c.add(b, BorderLayout.SOUTH);
        return c;
    }

    private Window ownerWindow() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void rename() {
        String name = newName.getText().trim();
        if (name.isEmpty()) {
            name = GameDialog.promptText(
                    ownerWindow(),
                    "Ganti Nama Karakter",
                    "Masukkan nama karakter baru (3-20 karakter, biaya " + AccountService.RENAME_COST + " gold):",
                    host.player().getName(),
                    "Lanjutkan"
            );
            if (name == null) return;
        }
        boolean ok = GameDialog.confirm(
                ownerWindow(),
                "Ganti Nama Karakter",
                "Ganti nama karakter menjadi \"" + name + "\"?\nBiaya: " + AccountService.RENAME_COST + " gold.",
                "Ganti Nama",
                Theme.GOLD_DARK
        );
        if (!ok) return;
        try {
            String msg = host.services().account().renameCharacter(host.player(), name);
            newName.setText(""); host.reload(); host.toast(msg);
        } catch (IllegalArgumentException ex) { fail(ex.getMessage()); }
    }

    private void reset() {
        String pw = GameDialog.promptPassword(
                ownerWindow(),
                "Reset Akun",
                "Semua progres, level, gold, dan isi inventori akan hilang serta kembali ke awal. Lanjutkan?",
                "Reset Akun",
                Theme.WARNING
        );
        if (pw == null) return;
        try {
            String msg = host.services().account().resetAccount(host.player(), pw);
            host.reload();
            host.toast(msg);
        } catch (IllegalArgumentException ex) { fail(ex.getMessage()); }
    }

    private void delete() {
        String pw = GameDialog.promptPassword(
                ownerWindow(),
                "Hapus Akun",
                "Akun akan dihapus PERMANEN beserta semua datanya dan tidak bisa dikembalikan. Lanjutkan?",
                "Hapus Permanen",
                Theme.RED
        );
        if (pw == null) return;
        try {
            host.services().account().deleteAccount(host.player(), pw);
            com.playwa.service.SessionManager.clearSession();
            GameDialog.alert(
                    ownerWindow(),
                    "Akun Dihapus",
                    "Akunmu sudah dihapus permanen. Sampai jumpa, petualang!",
                    Theme.GOLD_DARK
            );
            host.signOut();
        } catch (IllegalArgumentException ex) { fail(ex.getMessage()); }
    }

    private void fail(String message) {
        GameDialog.alert(ownerWindow(), "Gagal", message, Theme.HP);
    }

    @Override public void refresh() {
        Player p = host.player();
        profilePhoto.setIcon(ProfileBorder.decorateAvatar(CharacterImage.avatar(72), p.getEquippedBorder(), 72));
        username.setText(p.getUsername()); hero.setText(p.getName()); level.setText("" + p.getLevel()); gold.setText(p.getGold() + " gold");
        rebuildBorderGrid(p);
        boolean can = p.getGold() >= AccountService.RENAME_COST;
        renameBtn.setEnabled(can);
        renameBtn.setToolTipText(can ? null : "Gold belum cukup");
    }
}
