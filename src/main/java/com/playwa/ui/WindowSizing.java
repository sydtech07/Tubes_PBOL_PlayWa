package com.playwa.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;

/** Ukuran jendela awal yang mengikuti area kerja layar, termasuk taskbar/dock. */
final class WindowSizing {
    private WindowSizing() {}

    static void initialize(Window window, Component owner,
                           int preferredWidth, int preferredHeight,
                           int minimumWidth, int minimumHeight) {
        Dimension available = availableScreen(owner != null ? owner : window);
        int width = Math.min(preferredWidth, Math.max(640, available.width - 24));
        int height = Math.min(preferredHeight, Math.max(480, available.height - 24));
        window.setMinimumSize(new Dimension(Math.min(minimumWidth, width), Math.min(minimumHeight, height)));
        window.setSize(width, height);
        window.setLocationRelativeTo(owner);
    }

    private static Dimension availableScreen(Component anchor) {
        GraphicsConfiguration configuration = anchor != null
                ? anchor.getGraphicsConfiguration()
                : null;
        if (configuration == null) {
            configuration = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration();
        }
        Rectangle bounds = configuration.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        return new Dimension(
                Math.max(640, bounds.width - insets.left - insets.right),
                Math.max(480, bounds.height - insets.top - insets.bottom)
        );
    }
}
