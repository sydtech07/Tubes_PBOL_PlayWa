package com.playwa.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Panel container dengan transisi fade-in + slide-up halus tanpa ghosting antar-tab. */
public class PageTransitionPanel extends JPanel {

    private static final long DURATION_NANOS = 180_000_000L; // ~180 ms

    private BufferedImage incomingSnapshot;
    private long startNanos = 0L;
    private float progress = 1.0f;
    private final Timer transitionTimer;

    public PageTransitionPanel() {
        this(new BorderLayout());
    }

    public PageTransitionPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        transitionTimer = new Timer(10, e -> {
            long elapsed = Math.max(0L, System.nanoTime() - startNanos);
            progress = Math.min(1.0f, (float) elapsed / (float) DURATION_NANOS);
            if (progress >= 1.0f) {
                incomingSnapshot = null;
                progress = 1.0f;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
    }

    public void captureBeforeSwitch() {
        if (transitionTimer.isRunning()) {
            transitionTimer.stop();
        }
        incomingSnapshot = null;
        progress = 1.0f;
    }

    public void playTransition() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            incomingSnapshot = null;
            progress = 1.0f;
            repaint();
            return;
        }

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            super.paint(g2);
        } finally {
            g2.dispose();
        }

        incomingSnapshot = img;
        startNanos = System.nanoTime();
        progress = 0.0f;
        if (!transitionTimer.isRunning()) {
            transitionTimer.start();
        }
        repaint();
    }

    @Override
    public void paint(Graphics g) {
        if (progress >= 1.0f || incomingSnapshot == null) {
            super.paint(g);
            return;
        }

        float eased = 1.0f - (float) Math.pow(1.0f - progress, 3);
        int offsetY = Math.round(12.0f * (1.0f - eased));

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1.0f, eased)));
            g2.drawImage(incomingSnapshot, 0, offsetY, null);
        } finally {
            g2.dispose();
        }
    }
}