package com.playwa.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.Random;

/** Latar game: gradasi gelap dengan cahaya emas lembut di pojok kanan atas. */
public class GameBackground extends JPanel {
    public GameBackground(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setPaint(new GradientPaint(0, 0, new Color(0x1B2030), 0, getHeight(), Theme.BG));
        g2.fillRect(0, 0, getWidth(), getHeight());

        int w = getWidth(), h = getHeight();
        float radius = Math.max(w, h) * 0.62f;
        g2.setPaint(new RadialGradientPaint(w * 0.78f, h * 0.12f, radius, new float[]{0f, 1f},
            new Color[]{new Color(229, 185, 87, 28), new Color(229, 185, 87, 0)}));
        g2.fillRect(0, 0, w, h);

        // Siluet pegunungan jauh memberi suasana dunia fantasi tanpa menutupi komponen UI.
        int horizon = (int) (h * 0.76);
        Path2D far = new Path2D.Float();
        far.moveTo(0, horizon + 35); far.lineTo(w * 0.12, horizon - 65); far.lineTo(w * 0.22, horizon - 12);
        far.lineTo(w * 0.36, horizon - 112); far.lineTo(w * 0.49, horizon - 22); far.lineTo(w * 0.64, horizon - 86);
        far.lineTo(w * 0.78, horizon - 10); far.lineTo(w * 0.91, horizon - 70); far.lineTo(w, horizon + 4);
        far.lineTo(w, h); far.lineTo(0, h); far.closePath();
        g2.setPaint(new GradientPaint(0, horizon - 100, new Color(69, 77, 97, 30), 0, h, new Color(13, 17, 24, 0)));
        g2.fill(far);

        Path2D near = new Path2D.Float();
        near.moveTo(0, horizon + 42); near.lineTo(w * 0.18, horizon - 7); near.lineTo(w * 0.31, horizon + 38);
        near.lineTo(w * 0.48, horizon - 33); near.lineTo(w * 0.61, horizon + 36); near.lineTo(w * 0.77, horizon - 14);
        near.lineTo(w * 0.9, horizon + 28); near.lineTo(w, horizon - 6); near.lineTo(w, h); near.lineTo(0, h); near.closePath();
        g2.setColor(new Color(6, 9, 14, 18)); g2.fill(near);

        // Bintang kecil tetap statis agar rendering ringan dan tidak berkedip.
        Random stars = new Random(17);
        g2.setColor(new Color(238, 221, 176, 48));
        int starZone = Math.max(1, (int) (h * 0.55));
        for (int i = 0; i < 42; i++) {
            int x = stars.nextInt(Math.max(1, w));
            int y = stars.nextInt(starZone);
            int d = i % 7 == 0 ? 2 : 1;
            g2.fillOval(x, y, d, d);
        }
        g2.dispose();
    }
}
