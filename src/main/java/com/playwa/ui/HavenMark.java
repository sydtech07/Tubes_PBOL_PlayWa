package com.playwa.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Lambang kompas Haven yang dipakai konsisten di lobby, login, dan dialog. */
final class HavenMark extends JComponent {
    private final int size;

    HavenMark(int size) {
        this.size = Math.max(32, size);
        setPreferredSize(new Dimension(this.size, this.size));
        setMinimumSize(new Dimension(this.size, this.size));
        setMaximumSize(new Dimension(this.size, this.size));
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Theme.smooth(g);

        double scale = Math.min(getWidth(), getHeight()) / 64.0;
        g.translate((getWidth() - 64 * scale) / 2.0, (getHeight() - 64 * scale) / 2.0);
        g.scale(scale, scale);

        g.setColor(new Color(Theme.GOLD.getRed(), Theme.GOLD.getGreen(), Theme.GOLD.getBlue(), 24));
        g.fillOval(3, 3, 58, 58);

        Path2D shield = new Path2D.Double();
        shield.moveTo(32, 6);
        shield.lineTo(52, 14);
        shield.lineTo(50, 36);
        shield.quadTo(48, 48, 32, 58);
        shield.quadTo(16, 48, 14, 36);
        shield.lineTo(12, 14);
        shield.closePath();

        g.setPaint(new GradientPaint(0, 8, new Color(0x33304A), 0, 58, new Color(0x10131D)));
        g.fill(shield);
        g.setColor(new Color(Theme.GOLD.getRed(), Theme.GOLD.getGreen(), Theme.GOLD.getBlue(), 210));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shield);

        Path2D compass = new Path2D.Double();
        compass.moveTo(32, 15);
        compass.lineTo(36, 27);
        compass.lineTo(48, 32);
        compass.lineTo(36, 36);
        compass.lineTo(32, 49);
        compass.lineTo(28, 36);
        compass.lineTo(16, 32);
        compass.lineTo(28, 27);
        compass.closePath();
        g.setPaint(new GradientPaint(25, 18, new Color(0xFFF0BB), 40, 48, Theme.GOLD));
        g.fill(compass);

        g.setColor(new Color(0x18151F));
        g.fillOval(29, 29, 6, 6);
        g.setColor(new Color(0xFFF0BB));
        g.fill(new Ellipse2D.Double(30.5, 30.5, 3, 3));

        g.dispose();
    }
}
