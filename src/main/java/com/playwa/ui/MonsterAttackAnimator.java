package com.playwa.ui;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Point;

/**
 * Animasi serangan reusable untuk seluruh monster di semua dungeon.
 */
public final class MonsterAttackAnimator {

    private MonsterAttackAnimator() {}

    /**
     * Menjalankan animasi menerjang ke kiri (ke arah MC) lalu kembali ke posisi awal.
     *
     * @param target   komponen visual monster (JLabel / JPanel)
     * @param onImpact callback opsional saat puncak serangan (untuk memicu damage/efek ke MC)
     * @param onFinish callback opsional saat animasi selesai sepenuhnya
     */
    public static void playAttack(JComponent target, Runnable onImpact, Runnable onFinish) {
        if (target == null) {
            if (onImpact != null) onImpact.run();
            if (onFinish != null) onFinish.run();
            return;
        }

        final Point origin = target.getLocation();
        final int lungeDistance = 36; // jarak menerjang ke arah MC (px)
        final int totalFrames = 14;
        final int delayMs = 22;

        final boolean[] impactTriggered = {false};
        final int[] frame = {0};

        Timer timer = new Timer(delayMs, null);
        timer.addActionListener(e -> {
            frame[0]++;
            int f = frame[0];

            // Fase 1 (frame 1..6): menerjang cepat ke kiri + sedikit naik
            // Fase 2 (frame 7): titik impact (kena ke MC)
            // Fase 3 (frame 8..14): mundur kembali ke posisi awal
            double progress;
            if (f <= 6) {
                progress = f / 6.0;
            } else if (f <= 14) {
                progress = (14 - f) / 8.0;
            } else {
                target.setLocation(origin);
                target.repaint();
                timer.stop();
                if (onFinish != null) {
                    onFinish.run();
                }
                return;
            }

            // Ease-out / smooth curve
            double eased = 1.0 - Math.pow(1.0 - progress, 2.0);
            int offsetX = (int) Math.round(-lungeDistance * eased);
            int offsetY = (int) Math.round(-6.0 * Math.sin(progress * Math.PI));

            target.setLocation(origin.x + offsetX, origin.y + offsetY);
            target.repaint();

            if (f == 7 && !impactTriggered[0]) {
                impactTriggered[0] = true;
                if (onImpact != null) {
                    onImpact.run();
                }
            }
        });

        timer.start();
    }
}