package com.playwa.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

/** Utilitas smooth inertial scrolling & penataan scrollbar seragam untuk seluruh JScrollPane. */
public final class SmoothScroll {

    private SmoothScroll() {}

    /** Pasang animasi smooth scroll dan gaya scrollbar berjarak ke satu JScrollPane tertentu. */
    public static void apply(JScrollPane scrollPane) {
        if (scrollPane == null || Boolean.TRUE.equals(scrollPane.getClientProperty("smoothScrollInstalled"))) {
            return;
        }
        scrollPane.putClientProperty("smoothScrollInstalled", Boolean.TRUE);
        scrollPane.setWheelScrollingEnabled(false);
        Theme.applyScrollBarTheme(scrollPane, 12, 4);

        final double[] targetY = {-1.0};
        final double[] currentY = {-1.0};

        Timer animTimer = new Timer(14, e -> {
            JScrollBar vBar = scrollPane.getVerticalScrollBar();
            if (vBar == null || !vBar.isVisible()) {
                ((Timer) e.getSource()).stop();
                targetY[0] = -1.0;
                currentY[0] = -1.0;
                return;
            }

            int max = Math.max(0, vBar.getMaximum() - vBar.getVisibleAmount());
            targetY[0] = Math.max(0.0, Math.min(max, targetY[0]));

            double diff = targetY[0] - currentY[0];
            if (Math.abs(diff) < 0.6) {
                currentY[0] = targetY[0];
                vBar.setValue((int) Math.round(currentY[0]));
                ((Timer) e.getSource()).stop();
                targetY[0] = -1.0;
                currentY[0] = -1.0;
            } else {
                currentY[0] += diff * 0.24;
                vBar.setValue((int) Math.round(currentY[0]));
            }
        });

        MouseWheelListener wheelHandler = (MouseWheelEvent e) -> {
            JScrollBar vBar = scrollPane.getVerticalScrollBar();
            if (vBar == null || !vBar.isVisible()) {
                Container parent = scrollPane.getParent();
                while (parent != null) {
                    if (parent instanceof JScrollPane parentScroll) {
                        parentScroll.dispatchEvent(SwingUtilities.convertMouseEvent(scrollPane, e, parentScroll));
                        break;
                    }
                    parent = parent.getParent();
                }
                return;
            }

            e.consume();
            int max = Math.max(0, vBar.getMaximum() - vBar.getVisibleAmount());
            if (currentY[0] < 0) {
                currentY[0] = vBar.getValue();
            }
            if (targetY[0] < 0) {
                targetY[0] = vBar.getValue();
            }

            double step = e.getPreciseWheelRotation() * Math.max(48, vBar.getUnitIncrement(1) * 3);
            targetY[0] = Math.max(0.0, Math.min(max, targetY[0] + step));

            if (!animTimer.isRunning()) {
                animTimer.start();
            }
        };

        scrollPane.addMouseWheelListener(wheelHandler);
    }

    /** Pasang smooth scroll & tema scrollbar secara rekursif ke semua JScrollPane dan JComboBox di dalam container. */
    public static void applyRecursively(Container root) {
        if (root == null) return;
        if (root instanceof JScrollPane sp) {
            apply(sp);
        } else if (root instanceof JComboBox<?> combo) {
            Theme.style(combo);
        }
        for (Component child : root.getComponents()) {
            if (child instanceof Container c) {
                applyRecursively(c);
            }
        }
    }
}