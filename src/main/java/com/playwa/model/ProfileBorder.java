package com.playwa.model;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Map;

/** Daftar 10 border kosmetik foto profil berbentuk lingkaran yang diproses otomatis dari raw_borders.jpg. */
public enum ProfileBorder {
    RUSTY_OAK("rusty_oak", "Rusty Oak", "Bonus Daily Weeks Hari 1", 0, 0),
    COPPER_VANGUARD("copper_vanguard", "Copper Vanguard", "Bonus Daily Weeks Hari 3", 1, 0),
    LAPIS_SENTINEL("lapis_sentinel", "Lapis Sentinel", "Hadiah Petualangan & Berburu", 2, 0),
    FOREST_RANGER("forest_ranger", "Forest Ranger", "Hadiah Petualangan & Berburu", 3, 0),
    CRIMSON_EMBER("crimson_ember", "Crimson Ember", "Hadiah Menang Dungeon", 0, 1),
    FROST_WARD("frost_ward", "Frost Ward", "Hadiah Menang Dungeon", 2, 1),
    VOID_SHADOW("void_shadow", "Void Shadow", "Hadiah Menang Dungeon", 0, 2),
    AETHER_GLOW("aether_glow", "Aether Glow", "Bonus Daily Weeks Hari 7", 1, 2),
    DRAGON_SCALE("dragon_scale", "Dragon Scale", "Hadiah Menang Dungeon", 2, 2),
    CELESTIAL_RGB("celestial_rgb", "Celestial RGB", "Drop Langka Dungeon & Berburu", 3, 2);

    private static final Map<ProfileBorder, BufferedImage> CACHE = new EnumMap<>(ProfileBorder.class);
    private static BufferedImage spriteSheet;
    private static boolean sheetLoaded = false;

    private final String id;
    private final String displayName;
    private final String unlockSource;
    private final int col;
    private final int row;

    ProfileBorder(String id, String displayName, String unlockSource, int col, int row) {
        this.id = id;
        this.displayName = displayName;
        this.unlockSource = unlockSource;
        this.col = col;
        this.row = row;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getUnlockSource() { return unlockSource; }

    public static ProfileBorder fromId(String id) {
        if (id == null || id.isBlank()) return null;
        for (ProfileBorder border : values()) {
            if (border.id.equalsIgnoreCase(id.trim())) {
                return border;
            }
        }
        return null;
    }

    private static BufferedImage loadSheet() {
        if (sheetLoaded) return spriteSheet;
        sheetLoaded = true;

        try (InputStream in = ProfileBorder.class.getResourceAsStream("/images/borders/raw_borders.jpg")) {
            if (in != null) {
                spriteSheet = ImageIO.read(in);
                return spriteSheet;
            }
        } catch (Exception ignored) { }

        Path[] candidates = {
                Paths.get("src", "main", "resources", "images", "borders", "raw_borders.jpg"),
                Paths.get("playwa", "src", "main", "resources", "images", "borders", "raw_borders.jpg"),
                Paths.get("D:\\Semester 3\\PBOL\\PROJECT BASED\\playwaswing\\playwa\\src\\main\\resources\\images\\borders\\raw_borders.jpg")
        };
        for (Path p : candidates) {
            if (Files.exists(p)) {
                try {
                    spriteSheet = ImageIO.read(p.toFile());
                    return spriteSheet;
                } catch (Exception ignored) { }
            }
        }
        System.err.println("[ProfileBorder] raw_borders.jpg tidak ditemukan!");
        return null;
    }

    public BufferedImage getImage() {
        return CACHE.computeIfAbsent(this, b -> {
            BufferedImage sheet = loadSheet();
            if (sheet == null) return null;

            int w = sheet.getWidth();
            int h = sheet.getHeight();

            double topMargin = h * 0.085;
            double gridHeight = h - topMargin;
            double cellW = w / 4.0;
            double cellH = gridHeight / 3.0;

            double cx = (b.col + 0.5) * cellW;
            double cy = topMargin + (b.row * cellH) + (cellH * 0.445);

            int size = (int) Math.round(Math.min(cellW, cellH) * 0.80);
            int startX = Math.max(0, (int) Math.round(cx - size / 2.0));
            int startY = Math.max(0, (int) Math.round(cy - size / 2.0));
            int cropW = Math.min(size, w - startX);
            int cropH = Math.min(size, h - startY);

            BufferedImage cropped = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = cropped.createGraphics();
            g.drawImage(sheet, 0, 0, cropW, cropH, startX, startY, startX + cropW, startY + cropH, null);
            g.dispose();

            makeTransparent(cropped);
            return toCircularRing(cropped);
        });
    }

    private static void makeTransparent(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();

        // 1. Hapus latar hitam di luar bingkai
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                if (r < 32 && g < 32 && b < 32) {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }

        // 2. Flood-fill dari pusat bingkai untuk menghapus kotak checkerboard hitam-putih/abu-abu di bagian dalam
        boolean[][] visited = new boolean[w][h];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        int midX = w / 2, midY = h / 2;

        for (int dy = -8; dy <= 8; dy++) {
            for (int dx = -8; dx <= 8; dx++) {
                int sx = midX + dx, sy = midY + dy;
                if (sx >= 0 && sx < w && sy >= 0 && sy < h && !visited[sx][sy]) {
                    visited[sx][sy] = true;
                    queue.add(new int[]{sx, sy});
                }
            }
        }

        int marginOuter = (int) (w * 0.09);
        int[] dx4 = {1, -1, 0, 0};
        int[] dy4 = {0, 0, 1, -1};

        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            int x = p[0], y = p[1];
            img.setRGB(x, y, 0x00000000);

            for (int i = 0; i < 4; i++) {
                int nx = x + dx4[i];
                int ny = y + dy4[i];
                if (nx < marginOuter || nx >= w - marginOuter || ny < marginOuter || ny >= h - marginOuter) {
                    continue;
                }
                if (visited[nx][ny]) continue;
                visited[nx][ny] = true;

                int rgb = img.getRGB(nx, ny);
                int alpha = (rgb >>> 24) & 0xFF;
                if (alpha == 0) {
                    queue.add(new int[]{nx, ny});
                    continue;
                }
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                boolean isNeutralChecker = (max - min) <= 26 && max <= 175;
                if (isNeutralChecker) {
                    queue.add(new int[]{nx, ny});
                }
            }
        }
    }

    /**
     * Mengubah bingkai persegi menjadi cincin lingkaran utuh 360 derajat yang menutup penuh tepi avatar bulat.
     */
    private static BufferedImage toCircularRing(BufferedImage squareBorder) {
        int w = squareBorder.getWidth();
        int h = squareBorder.getHeight();

        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((squareBorder.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX <= minX || maxY <= minY) {
            return squareBorder;
        }

        double boxCenterX = (minX + maxX) / 2.0;
        double boxCenterY = (minY + maxY) / 2.0;
        double halfW = (maxX - minX) / 2.0;
        double halfH = (maxY - minY) / 2.0;

        int outSize = w;
        BufferedImage circle = new BufferedImage(outSize, outSize, BufferedImage.TYPE_INT_ARGB);
        double outCenter = (outSize - 1) / 2.0;

        // Cincin dibuat tebal ke dalam (0.315) & penuh ke luar (0.495) agar menutup lingkaran ungu bawaan avatar
        double rInner = outSize * 0.315;
        double rOuter = outSize * 0.495;

        double sqInner = 0.64;
        double sqOuter = 0.95;

        for (int y = 0; y < outSize; y++) {
            for (int x = 0; x < outSize; x++) {
                double dx = x - outCenter;
                double dy = y - outCenter;
                double dist = Math.hypot(dx, dy);

                if (dist < rInner || dist > rOuter) {
                    continue;
                }

                double ringT = (dist - rInner) / (rOuter - rInner);
                double sqFactor = sqInner + ringT * (sqOuter - sqInner);

                double angle = Math.atan2(dy, dx);
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                double maxAbs = Math.max(Math.abs(cos), Math.abs(sin));

                double dirX = cos / maxAbs;
                double dirY = sin / maxAbs;

                int sx = (int) Math.round(boxCenterX + dirX * sqFactor * halfW);
                int sy = (int) Math.round(boxCenterY + dirY * sqFactor * halfH);

                int argb = sampleNearestOpaque(squareBorder, sx, sy, boxCenterX, boxCenterY, dirX, dirY, halfW, halfH);
                if (((argb >>> 24) & 0xFF) > 0) {
                    circle.setRGB(x, y, argb);
                }
            }
        }
        return circle;
    }

    /** Jika titik sampel jatuh di celah transparansi kecil pada bingkai, cari piksel bingkai terdekat di arah radial yang sama. */
    private static int sampleNearestOpaque(BufferedImage img, int sx, int sy,
                                           double cx, double cy, double dirX, double dirY,
                                           double halfW, double halfH) {
        int w = img.getWidth(), h = img.getHeight();
        if (sx >= 0 && sx < w && sy >= 0 && sy < h) {
            int c = img.getRGB(sx, sy);
            if (((c >>> 24) & 0xFF) > 0) return c;
        }
        for (double f = 0.78; f >= 0.56; f -= 0.03) {
            int tx = (int) Math.round(cx + dirX * f * halfW);
            int ty = (int) Math.round(cy + dirY * f * halfH);
            if (tx >= 0 && tx < w && ty >= 0 && ty < h) {
                int c = img.getRGB(tx, ty);
                if (((c >>> 24) & 0xFF) > 0) return c;
            }
        }
        for (double f = 0.80; f <= 0.98; f += 0.03) {
            int tx = (int) Math.round(cx + dirX * f * halfW);
            int ty = (int) Math.round(cy + dirY * f * halfH);
            if (tx >= 0 && tx < w && ty >= 0 && ty < h) {
                int c = img.getRGB(tx, ty);
                if (((c >>> 24) & 0xFF) > 0) return c;
            }
        }
        return 0;
    }

    public static ProfileBorder borderForDailyDay(int dayNumber) {
        return switch (dayNumber) {
            case 1 -> RUSTY_OAK;
            case 3 -> COPPER_VANGUARD;
            case 7 -> AETHER_GLOW;
            default -> null;
        };
    }

    /** Menggabungkan ikon avatar bulat dengan cincin border aktif tanpa memunculkan bingkai ungu bawaan. */
    public static Icon decorateAvatar(Icon baseAvatar, String equippedBorderId, int size) {
        ProfileBorder border = fromId(equippedBorderId);
        BufferedImage borderImg = (border != null) ? border.getImage() : null;
        if (borderImg == null) {
            return baseAvatar;
        }
        BufferedImage combined = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = combined.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int clipDia = (int) Math.round(size * 0.68);
        int clipPad = (size - clipDia) / 2;

        int drawSize = (int) Math.round(size * 0.78);
        int drawPad = (size - drawSize) / 2;

        if (baseAvatar != null) {
            BufferedImage rawAvatar = new BufferedImage(baseAvatar.getIconWidth(), baseAvatar.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D ag = rawAvatar.createGraphics();
            baseAvatar.paintIcon(null, ag, 0, 0);
            ag.dispose();

            Shape oldClip = g.getClip();
            g.setClip(new Ellipse2D.Double(clipPad, clipPad, clipDia, clipDia));
            g.drawImage(rawAvatar, drawPad, drawPad, drawSize, drawSize, null);
            g.setClip(oldClip);
        }

        g.drawImage(borderImg, 0, 0, size, size, null);
        g.dispose();
        return new ImageIcon(combined);
    }

    /** Membuat preview thumbnail border untuk galeri di halaman profil. */
    public Icon previewIcon(int size) {
        BufferedImage img = getImage();
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (img != null) {
            g.drawImage(img, 0, 0, size, size, null);
        } else {
            g.setColor(new Color(0x3A3F52));
            g.drawRect(2, 2, size - 5, size - 5);
        }
        g.dispose();
        return new ImageIcon(canvas);
    }
}