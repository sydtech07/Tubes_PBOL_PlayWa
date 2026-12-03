
package com.playwa.ui;

import javax.swing.*;
import java.awt.*;

public class AuthFrame extends JFrame {

    public AuthFrame(Services s) {
        setTitle("Play W.A | World Adventure");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        AudioManager.playLoop("/audio/lobby.wav");

        setSize(1280, 800);
        setMinimumSize(new Dimension(1000, 650));
        setLocationRelativeTo(null);
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);

        root.add(new AuthPanel(s, p -> {
            MainFrame mainFrame = new MainFrame(s, p);
            mainFrame.setLocationRelativeTo(null);
            mainFrame.setVisible(true);

            dispose();
        }), BorderLayout.CENTER);

        setContentPane(root);
    }
}
