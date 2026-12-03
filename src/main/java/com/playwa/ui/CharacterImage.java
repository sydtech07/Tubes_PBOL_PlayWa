package com.playwa.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.WeakHashMap;

/**
 * Generator visual & animasi prosedural 2D untuk Karakter Utama (MC) Play W.A.
 * Mendukung pose IDLE, WALK (berjalan menghadap kanan), ATTACK, HURT, dan REST (tidur / ngorok Zzz).
 */
final class CharacterImage {

    enum Pose {
        IDLE,
        WALK,
        ATTACK,
        HURT,
        REST
    }

    private static final WeakHashMap<JLabel, AnimState> ANIMATED_LABELS = new WeakHashMap<>();

    private static final class AnimState {
        Pose pose;
        int width;
        int height;
        int tick;
        final Timer timer;

        AnimState(JLabel target, Pose initialPose, int width, int height) {
            this.pose = initialPose;
            this.width = width;
            this.height = height;
            this.timer = new Timer(55, e -> {
                if (!target.isDisplayable()) {
                    return;
                }
                tick = (tick + 1) % 360;
                target.setIcon(sprite(pose, width, height, tick));
            });
            this.timer.start();
        }
    }

    private CharacterImage() {}

    /** Pasang animasi gerakan halus otomatis pada JLabel (Lobby & Battle). */
    static void attachAnimated(JLabel label, Pose pose, int width, int height) {
        AnimState state = ANIMATED_LABELS.get(label);
        if (state == null) {
            state = new AnimState(label, pose, width, height);
            ANIMATED_LABELS.put(label, state);
        } else {
            state.pose = pose;
            state.width = width;
            state.height = height;
            if (!state.timer.isRunning()) {
                state.timer.start();
            }
        }
        label.setIcon(sprite(pose, width, height, state.tick));
    }

    /** Ubah pose karakter yang sedang beranimasi (IDLE, WALK, ATTACK, HURT, REST). */
    static void setAnimatedPose(JLabel label, Pose pose) {
        AnimState state = ANIMATED_LABELS.get(label);
        if (state != null) {
            state.pose = pose;
            label.setIcon(sprite(pose, state.width, state.height, state.tick));
        }
    }

    static Icon avatar(int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        Theme.smooth(g);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(size * 0.5f, size * 0.45f),
                size * 0.52f,
                new float[]{0f, 0.78f, 1f},
                new Color[]{new Color(0x36284C), new Color(0x181324), new Color(0x0C0A12)}
        ));
        g.fillOval(1, 1, size - 2, size - 2);

        Shape prevClip = g.getClip();
        g.setClip(new Ellipse2D.Float(2, 2, size - 4, size - 4));

        double s = size / 64.0;
        g.scale(s, s);
        drawBustPortrait(g);

        g.setClip(prevClip);
        g.setTransform(new AffineTransform());

        g.setColor(new Color(0xB892FF));
        g.setStroke(new BasicStroke(Math.max(1.6f, size * 0.04f)));
        g.drawOval(1, 1, size - 3, size - 3);

        g.dispose();
        return new ImageIcon(out);
    }

    static Icon sprite(Pose pose, int width, int height) {
        return sprite(pose, width, height, 0);
    }

    static Icon sprite(Pose pose, int width, int height, int tick) {
        return new ImageIcon(render(width, height, pose, tick));
    }

    static BufferedImage render(int width, int height, Pose pose) {
        return render(width, height, pose, 0);
    }

    static BufferedImage render(int width, int height, Pose pose, int tick) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.smooth(g);

        double speed = switch (pose) {
            case WALK -> 0.26;
            case REST -> 0.11;
            default -> 0.16;
        };
        double phase = tick * speed;
        double breathe = Math.sin(phase);
        double sway = Math.cos(phase * 0.5);
        double scarfWave = Math.sin(phase * (pose == Pose.REST ? 0.75 : 1.45));
        double glowPulse = 0.5 + 0.5 * Math.sin(phase * 1.4);

        Color auraColor = switch (pose) {
            case ATTACK -> new Color(165, 110, 255, (int) (95 + 35 * glowPulse));
            case HURT -> new Color(240, 65, 85, (int) (95 + 40 * glowPulse));
            case REST -> new Color(90, 200, 175, (int) (65 + 30 * glowPulse));
            case WALK -> new Color(95, 225, 165, (int) (75 + 30 * glowPulse));
            case IDLE -> new Color(130, 95, 220, (int) (60 + 25 * glowPulse));
        };
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(width * 0.5f, height * 0.90f),
                Math.max(20f, Math.min(width, height) * 0.42f),
                new float[]{0f, 1f},
                new Color[]{auraColor, new Color(0, 0, 0, 0)}
        ));
        g.fillOval((int) (width * 0.12), (int) (height * 0.80), (int) (width * 0.76), (int) (height * 0.16));

        double sx = width / 220.0;
        double sy = height / 280.0;
        double scale = Math.min(sx, sy);
        double ox = (width - 220.0 * scale) / 2.0;
        double oy = (height - 280.0 * scale) / 2.0;

        g.translate(ox, oy);
        g.scale(scale, scale);

        drawFullBody(g, pose, breathe, sway, scarfWave, glowPulse, tick);

        g.dispose();
        return img;
    }

    private static void drawBustPortrait(Graphics2D g) {
        g.setColor(new Color(0x232030));
        g.fillRoundRect(10, 44, 44, 24, 14, 14);
        g.setColor(new Color(0xB8C2D8));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(10, 44, 44, 24, 14, 14);

        g.setColor(new Color(0x8C2644));
        g.fillRoundRect(14, 39, 36, 11, 8, 8);
        g.setColor(new Color(0x5B152B));
        g.drawLine(16, 44, 48, 43);

        g.setColor(new Color(0xD8AA8C));
        g.fillRect(27, 34, 10, 8);
        g.setColor(new Color(0xEBC1A4));
        g.fillRoundRect(20, 14, 24, 24, 11, 11);

        g.setColor(new Color(0x1B1726));
        g.drawLine(24, 23, 29, 24);
        g.drawLine(35, 24, 40, 23);
        g.setColor(new Color(0xC27BFF));
        g.fillOval(25, 24, 4, 3);
        g.fillOval(35, 24, 4, 3);

        g.setColor(new Color(0x2D273E));
        Polygon hair = new Polygon(
                new int[]{16, 20, 25, 31, 36, 43, 48, 45, 39, 32, 24, 18},
                new int[]{23, 11, 7, 10, 6, 11, 22, 18, 15, 18, 15, 20},
                12
        );
        g.fillPolygon(hair);
        g.setColor(new Color(0x7B6BA8));
        g.setStroke(new BasicStroke(1.1f));
        g.drawPolygon(hair);
    }

    private static void drawFullBody(
            Graphics2D g,
            Pose pose,
            double breathe,
            double sway,
            double scarfWave,
            double glowPulse,
            int tick
    ) {
        double stride = Math.sin(tick * 0.28); // Ayunan langkah kaki saat WALK

        double bodyShiftX = switch (pose) {
            case ATTACK -> 15.0 + sway * 2.0;
            case HURT -> -12.0 + sway * 2.5;
            case WALK -> 5.0 + Math.cos(tick * 0.28) * 3.5;
            case REST -> sway * 1.2;
            case IDLE -> sway * 2.2;
        };
        double bodyShiftY = switch (pose) {
            case ATTACK -> -4.0 + breathe * 1.8;
            case HURT -> 4.0 + breathe * 1.5;
            case WALK -> -Math.abs(stride) * 4.5; // Naik sedikit di tengah langkah
            case REST -> 7.0 + breathe * 3.8;
            case IDLE -> breathe * 2.4;
        };
        double torsoTilt = switch (pose) {
            case ATTACK -> Math.toRadians(12) + Math.toRadians(sway * 1.8);
            case HURT -> Math.toRadians(-12) + Math.toRadians(sway * 2.0);
            case WALK -> Math.toRadians(7.5 + stride * 2.0); // Condong maju menghadap kanan
            case REST -> Math.toRadians(6 + breathe * 2.2);
            case IDLE -> Math.toRadians(sway * 2.2);
        };

        // 1. Selendang / jubah belakang berkibar ke kiri (karena karakter menghadap kanan)
        g.setColor(new Color(0x7A203B));
        int tailX = (int) (38 + bodyShiftX * 0.5 - scarfWave * (pose == Pose.REST ? 5 : 13));
        int tailY = (int) (196 + scarfWave * (pose == Pose.REST ? 3 : 7));
        Polygon cloak = new Polygon(
                new int[]{
                        (int) (88 + bodyShiftX),
                        (int) (132 + bodyShiftX),
                        (int) (142 + bodyShiftX * 0.7 + scarfWave * 5),
                        tailX
                },
                new int[]{
                        (int) (88 + bodyShiftY),
                        (int) (88 + bodyShiftY),
                        192,
                        tailY
                },
                4
        );
        g.fillPolygon(cloak);
        g.setColor(new Color(0x491022));
        g.setStroke(new BasicStroke(2f));
        g.drawPolygon(cloak);

        // 2. Kaki zirah gelap berlis perak (melangkah bergantian saat WALK)
        int hipLx = (int) (96 + bodyShiftX * 0.5);
        int hipRx = (int) (124 + bodyShiftX * 0.5);
        int hipY = (int) (164 + bodyShiftY * 0.5);

        int leftKneeX, leftKneeY, leftFootX, leftFootY;
        int rightKneeX, rightKneeY, rightFootX, rightFootY;

        if (pose == Pose.WALK) {
            leftKneeX = (int) (94 - stride * 12);
            leftKneeY = (int) (208 - Math.max(0, -stride) * 7);
            leftFootX = (int) (84 - stride * 20);
            leftFootY = (int) (252 - Math.max(0, -stride) * 10);

            rightKneeX = (int) (130 + stride * 12);
            rightKneeY = (int) (208 - Math.max(0, stride) * 7);
            rightFootX = (int) (136 + stride * 20);
            rightFootY = (int) (252 - Math.max(0, stride) * 10);
        } else {
            leftKneeX = pose == Pose.ATTACK ? 80 : (pose == Pose.HURT ? 78 : (pose == Pose.REST ? 85 : 88));
            leftKneeY = 214;
            leftFootX = 82;
            leftFootY = 254;

            rightKneeX = pose == Pose.ATTACK ? 144 : (pose == Pose.HURT ? 124 : (pose == Pose.REST ? 135 : 132));
            rightKneeY = 214;
            rightFootX = pose == Pose.ATTACK ? 150 : 136;
            rightFootY = 254;
        }

        drawLeg(g, hipLx, hipY, leftKneeX, leftKneeY, leftFootX, leftFootY);
        drawLeg(g, hipRx, hipY, rightKneeX, rightKneeY, rightFootX, rightFootY);

        // Transformasi tubuh atas
        Graphics2D upper = (Graphics2D) g.create();
        upper.translate(110 + bodyShiftX, 145 + bodyShiftY);
        upper.rotate(torsoTilt);
        upper.translate(-110, -145);

        // 3. Zirah dada obsidian berlis perak
        upper.setColor(new Color(0x211E2E));
        upper.fillRoundRect(82, 92, 56, 74, 16, 16);
        upper.setColor(new Color(0xB8C2D8));
        upper.setStroke(new BasicStroke(2f));
        upper.drawRoundRect(82, 92, 56, 74, 16, 16);

        // Sabuk gelap & gesper perak
        upper.setColor(new Color(0x36293B));
        upper.fillRect(83, 148, 54, 11);
        upper.setColor(new Color(0xC7D2E8));
        upper.drawRect(104, 147, 12, 13);

        // 4. Inti kristal dada
        Color coreColor = switch (pose) {
            case HURT -> new Color(0xFF4757);
            case REST -> new Color(0x64DFDF);
            default -> new Color(0xB87CFF);
        };
        int glowRadius = (int) (15 + 5 * glowPulse);
        upper.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), 65));
        upper.fillOval(110 - glowRadius, 121 - glowRadius, glowRadius * 2, glowRadius * 2);
        upper.setColor(coreColor);
        Polygon crystal = new Polygon(new int[]{110, 118, 110, 102}, new int[]{110, 121, 132, 121}, 4);
        upper.fillPolygon(crystal);
        upper.setColor(new Color(0xD8FFFF));
        upper.fillOval(108, 117, 4, 4);

        // 5. Pelindung bahu
        drawPauldron(upper, 69, 86);
        drawPauldron(upper, 130, 86);

        // 6. Syal merah-keunguan berkibar ke kiri saat berjalan ke kanan
        upper.setColor(new Color(0x942445));
        upper.fillRoundRect(84, 82, 52, 16, 12, 12);
        int scarfSpread = pose == Pose.WALK ? 11 : (pose == Pose.REST ? 6 : 8);
        Polygon scarfTail = new Polygon(
                new int[]{86, 58 - (int) (scarfWave * scarfSpread), 48 - (int) (scarfWave * (scarfSpread + 3)), 84},
                new int[]{90, 104 + (int) (scarfWave * 4), 119 + (int) (scarfWave * 6), 97},
                4
        );
        upper.fillPolygon(scarfTail);

        // 7. Kepala & ekspresi menghadap kanan
        Graphics2D headG = (Graphics2D) upper.create();
        if (pose == Pose.REST) {
            double nodAngle = Math.toRadians(11 + breathe * 4.5);
            headG.translate(110, 80);
            headG.rotate(nodAngle);
            headG.translate(-110, -80);
        }

        headG.setColor(new Color(0xEBC1A4));
        headG.fillRoundRect(91, 42, 38, 40, 16, 16);

        if (pose == Pose.REST) {
            headG.setColor(new Color(0x2B2338));
            headG.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            headG.drawArc(101, 58, 9, 6, 190, 160);
            headG.drawArc(117, 58, 9, 6, 190, 160);

            int snoreSize = (int) (4 + 3 * (0.5 + 0.5 * breathe));
            headG.setColor(new Color(0x8C4A4A));
            headG.fillOval(114 - snoreSize / 2, 71 - snoreSize / 2, snoreSize, snoreSize);
        } else {
            // Mata mengarah ke kanan (sedikit bergeser ke kanan)
            headG.setColor(pose == Pose.HURT ? new Color(0xFF5252) : new Color(0xC27BFF));
            headG.fillOval(103, 60, 6, 4);
            headG.fillOval(118, 60, 6, 4);
        }

        int hairTipShift = (int) (scarfWave * (pose == Pose.REST ? 1.5 : 4.0));
        headG.setColor(new Color(0x2F2940));
        Polygon hair = new Polygon(
                new int[]{85, 91, 100, 110, 120, 130, 137 + hairTipShift, 128, 118, 108, 97, 88},
                new int[]{56, 36, 28, 34, 27, 36, 53, 47, 43, 47, 43, 51},
                12
        );
        headG.fillPolygon(hair);
        headG.setColor(new Color(0x8876BA));
        headG.setStroke(new BasicStroke(1.6f));
        headG.drawPolygon(hair);
        headG.dispose();

        // 8. Lengan & Pedang
        drawWeaponAndArms(upper, pose, breathe, scarfWave, glowPulse, stride);

        upper.dispose();

        if (pose == Pose.REST) {
            drawSnoringZzz(g, tick);
        } else if (pose == Pose.ATTACK) {
            g.setColor(new Color(168, 105, 255, (int) (135 + 60 * glowPulse)));
            g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(75, 25, 135, 185, -50, 145);
        } else if (pose == Pose.HURT) {
            g.setColor(new Color(255, 65, 85, (int) (135 + 65 * glowPulse)));
            g.setStroke(new BasicStroke(4.5f));
            g.drawLine(62, 82, 152, 158);
            g.drawLine(152, 82, 62, 158);
        }
    }

    private static void drawSnoringZzz(Graphics2D g, int tick) {
        String[] letters = {"z", "Z", "Z"};
        for (int i = 0; i < 3; i++) {
            double progress = ((tick * 0.025) + i * 0.33) % 1.0;
            int zx = (int) (134 + i * 11 + Math.sin(progress * Math.PI * 2) * 5);
            int zy = (int) (54 - progress * 38);
            int alpha = (int) (Math.sin(progress * Math.PI) * 235);
            alpha = Math.max(0, Math.min(255, alpha));

            g.setFont(new Font("SansSerif", Font.BOLD, 12 + i * 3));
            g.setColor(new Color(145, 235, 255, alpha));
            g.drawString(letters[i], zx, zy);
        }
    }

    private static void drawLeg(Graphics2D g, int hipX, int hipY, int kneeX, int kneeY, int footX, int footY) {
        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x1B1826));
        g.drawLine(hipX, hipY, kneeX, kneeY);
        g.setColor(new Color(0x2B263B));
        g.drawLine(kneeX, kneeY, footX, footY);

        g.setColor(new Color(0xB8C2D8));
        g.fillOval(kneeX - 6, kneeY - 6, 12, 12);
        g.setColor(new Color(0x262133));
        g.fillRoundRect(footX - 10, footY - 6, 24, 12, 6, 6);
    }

    private static void drawPauldron(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x282338));
        g.fillRoundRect(x, y, 22, 18, 10, 10);
        g.setColor(new Color(0xB8C2D8));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(x, y, 22, 18, 10, 10);
    }

    private static void drawWeaponAndArms(
            Graphics2D g,
            Pose pose,
            double breathe,
            double scarfWave,
            double glowPulse,
            double stride
    ) {
        double swordAngle = switch (pose) {
            case ATTACK -> Math.toRadians(-38 + scarfWave * 4);
            case HURT -> Math.toRadians(48 + breathe * 4);
            case WALK -> Math.toRadians(34 + stride * 7);
            case REST -> Math.toRadians(152 + breathe * 2.0);
            case IDLE -> Math.toRadians(24 + breathe * 3.5);
        };

        g.setColor(new Color(0x282338));
        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int leftHandX = pose == Pose.ATTACK ? 62 : (pose == Pose.HURT ? 58 : (pose == Pose.REST ? 76 : (int) (70 + stride * 7)));
        int leftHandY = pose == Pose.ATTACK ? 124 : (pose == Pose.HURT ? 92 : (int) (136 + breathe * 2));
        g.drawLine(78, 102, leftHandX, leftHandY);

        int rightHandX = pose == Pose.ATTACK ? 152 : (pose == Pose.HURT ? 142 : (pose == Pose.REST ? 138 : (int) (145 - stride * 7)));
        int rightHandY = pose == Pose.ATTACK ? 114 : (pose == Pose.HURT ? 144 : (int) (134 + breathe * 2));
        g.drawLine(142, 102, rightHandX, rightHandY);

        Graphics2D sw = (Graphics2D) g.create();
        sw.translate(rightHandX, rightHandY);
        sw.rotate(swordAngle);

        sw.setColor(new Color(0x2A2238));
        sw.fillRect(-4, -14, 8, 22);
        sw.setColor(new Color(0xB8C2D8));
        sw.fillRoundRect(-16, -18, 32, 6, 4, 4);

        int glowAlpha = pose == Pose.REST ? 35 : (int) (80 + 45 * glowPulse);
        sw.setColor(new Color(148, 92, 255, glowAlpha));
        sw.fillRoundRect(-9, -112, 18, 96, 8, 8);

        sw.setPaint(new GradientPaint(0, -18, new Color(0x9F6BFF), 0, -110, new Color(0x88EEFF)));
        Polygon blade = new Polygon(new int[]{-6, 6, 5, 0, -5}, new int[]{-18, -18, -96, -112, -96}, 5);
        sw.fillPolygon(blade);

        sw.dispose();
    }
}