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
        if (scrollPane == null
                || Boolean.TRUE.equals(scrollPane.getClientProperty("smoothScrollInstalled"))) {
            return;
        }
        scrollPane.putClientProperty("smoothScrollInstalled", Boolean.TRUE);
        scrollPane.setWheelScrollingEnabled(false);
        Theme.applyScrollBarTheme(scrollPane, 12, 4);

        WheelAnimation horizontal = new WheelAnimation();
        WheelAnimation vertical = new WheelAnimation();

        MouseWheelListener wheelHandler = (MouseWheelEvent e) -> {
            JScrollBar hBar = scrollPane.getHorizontalScrollBar();
            if (e.isShiftDown() && hBar != null && hBar.isVisible()) {
                e.consume();
                horizontal.scroll(hBar, e.getPreciseWheelRotation());
                return;
            }

            JScrollBar vBar = scrollPane.getVerticalScrollBar();
            if (vBar == null || !vBar.isVisible()) {
                Container parent = scrollPane.getParent();
                while (parent != null) {
                    if (parent instanceof JScrollPane parentScroll) {
                        parentScroll.dispatchEvent(
                                SwingUtilities.convertMouseEvent(scrollPane, e, parentScroll));
                        break;
                    }
                    parent = parent.getParent();
                }
                return;
            }

            e.consume();
            vertical.scroll(vBar, e.getPreciseWheelRotation());
        };

        scrollPane.addMouseWheelListener(wheelHandler);
    }

    private static final class WheelAnimation {
        private final Timer timer = new Timer(14, e -> tick());
        private JScrollBar bar;
        private double current;
        private double target;

        private void scroll(JScrollBar bar, double rotation) {
            if (!timer.isRunning() || this.bar != bar) {
                this.bar = bar;
                current = bar.getValue();
                target = current;
            }

            double step = rotation * Math.max(48, bar.getUnitIncrement(1) * 3);
            target = clamp(target + step);
            timer.start();
        }

        private void tick() {
            if (!bar.isVisible() || bar.getValueIsAdjusting()) {
                timer.stop();
                return;
            }

            target = clamp(target);
            double remaining = target - current;
            if (Math.abs(remaining) < 0.6) {
                bar.setValue((int) Math.round(target));
                timer.stop();
                return;
            }

            current += remaining * 0.24;
            bar.setValue((int) Math.round(current));
        }

        private double clamp(double value) {
            int max = bar.getMaximum() - bar.getVisibleAmount();
            return Math.max(bar.getMinimum(), Math.min(max, value));
        }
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