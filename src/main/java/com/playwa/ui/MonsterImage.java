package com.playwa.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Memuat ikon Pixel Art monster dari satu sheet grid 5x2 (/images/monsters/monsters-atlas.png)
 * menggunakan koordinat crop relatif agar setiap monster tampil utuh tanpa terpotong.
 */
public final class MonsterImage {

    private static final String ATLAS_PATH = "/images/monsters/monsters-atlas.png";
    private static final Map<String, CropRect> MONSTER_CROPS = createMonsterCropMap();
    private static final Map<String, Icon> CACHE = new HashMap<>();

    private static BufferedImage atlas;

    private record CropRect(double x, double y, double w, double h) {}

    private MonsterImage() {}

    /** Mengembalikan ikon monster persegi dengan rasio tetap dan alpha transparan. */
    public static synchronized Icon icon(String monsterName, int size) {
        int safeSize = Math.max(24, size);
        String normalized = normalize(monsterName);
        String cacheKey = normalized + "@" + safeSize;
        return CACHE.computeIfAbsent(cacheKey, ignored -> createIcon(normalized, safeSize));
    }

    private static Icon createIcon(String normalizedName, int size) {
        try {
            BufferedImage tile = extractTile(normalizedName);
            return new ImageIcon(scalePixelArt(tile, size));
        } catch (IOException | RuntimeException ex) {
            System.err.println("Gagal memuat ikon monster '" + normalizedName + "': " + ex.getMessage());
            return new ImageIcon(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB));
        }
    }

    private static BufferedImage extractTile(String normalizedName) throws IOException {
        CropRect rect = MONSTER_CROPS.get(normalizedName);
        if (rect == null) {
            throw new IOException("Pemetaan crop monster tidak ditemukan untuk: " + normalizedName);
        }

        BufferedImage source = loadAtlas();
        int x = Math.max(0, (int) Math.round(rect.x() * source.getWidth()));
        int y = Math.max(0, (int) Math.round(rect.y() * source.getHeight()));
        int w = Math.max(1, (int) Math.round(rect.w() * source.getWidth()));
        int h = Math.max(1, (int) Math.round(rect.h() * source.getHeight()));

        if (x >= source.getWidth()) {
            x = Math.max(0, source.getWidth() - 1);
        }
        if (y >= source.getHeight()) {
            y = Math.max(0, source.getHeight() - 1);
        }
        if (x + w > source.getWidth()) {
            w = source.getWidth() - x;
        }
        if (y + h > source.getHeight()) {
            h = source.getHeight() - y;
        }

        return source.getSubimage(x, y, w, h);
    }

    private static BufferedImage loadAtlas() throws IOException {
        if (atlas != null) {
            return atlas;
        }

        try (var input = MonsterImage.class.getResourceAsStream(ATLAS_PATH)) {
            if (input == null) {
                throw new IOException("Atlas monster tidak ditemukan di classpath: " + ATLAS_PATH);
            }
            atlas = ImageIO.read(input);
            if (atlas == null) {
                throw new IOException("Format atlas monster tidak valid.");
            }
            return atlas;
        }
    }

    private static BufferedImage scalePixelArt(BufferedImage source, int size) {
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

        double scale = Math.min((double) size / source.getWidth(), (double) size / source.getHeight());
        int drawW = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int drawH = Math.max(1, (int) Math.round(source.getHeight() * scale));
        int offsetX = (size - drawW) / 2;
        int offsetY = (size - drawH) / 2;

        g2.drawImage(source, offsetX, offsetY, drawW, drawH, null);
        g2.dispose();
        return scaled;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static Map<String, CropRect> createMonsterCropMap() {
        Map<String, CropRect> map = new HashMap<>();

        // Baris 1 (y: 0.008 - 0.408, aman dari label teks di bawah sel baris 1 & mahkota utuh)
        putCrop(map, new CropRect(0.006, 0.008, 0.188, 0.400), "Slime");
        putCrop(map, new CropRect(0.206, 0.008, 0.188, 0.400), "Goblin");
        putCrop(map, new CropRect(0.406, 0.008, 0.188, 0.400), "Raja Goblin");
        putCrop(map, new CropRect(0.606, 0.008, 0.188, 0.400), "Serigala");
        putCrop(map, new CropRect(0.806, 0.008, 0.188, 0.400), "Laba-laba", "Laba Laba");

        // Baris 2 (y: 0.502 - 0.902, aman dari label teks di bawah sel baris 2)
        putCrop(map, new CropRect(0.006, 0.502, 0.188, 0.400), "Laba-laba Raksasa", "Laba Laba Raksasa");
        putCrop(map, new CropRect(0.206, 0.502, 0.188, 0.400), "Kerangka");
        putCrop(map, new CropRect(0.406, 0.502, 0.188, 0.400), "Orc");
        putCrop(map, new CropRect(0.606, 0.502, 0.188, 0.400), "Golem Batu");
        putCrop(map, new CropRect(0.806, 0.502, 0.188, 0.400), "Raja Naga");

        return Map.copyOf(map);
    }

    private static void putCrop(Map<String, CropRect> map, CropRect rect, String... names) {
        for (String name : names) {
            map.put(normalize(name), rect);
        }
    }
}