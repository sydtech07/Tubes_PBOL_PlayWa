package com.playwa.ui;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Memuat ikon Pixel Art dari atlas untuk Inventory, Pasar, dan Crafting.
 * Mendukung grid utama (6x9) dan grid kustom 4x4.
 */
public final class ItemImage {

    private static final String ATLAS_PATH = "/images/items/items-atlas.png";
    private static final int ATLAS_COLUMNS = 6;
    private static final int ATLAS_ROWS = 9;

    private static final String CUSTOM_ATLAS_PATH = "/images/items/items-custom-atlas.png";
    private static final int CUSTOM_COLUMNS = 4;
    private static final int CUSTOM_ROWS = 5;

    private static final Map<String, Integer> ITEM_INDEX = createItemMap();
    private static final Map<String, CropRect> CUSTOM_CROPS = createCustomCropMap();
    private static final Map<String, Icon> CACHE = new HashMap<>();

    private static BufferedImage atlas;
    private static BufferedImage customAtlas;

    /** Koordinat crop relatif (0.0 - 1.0) terhadap lebar/tinggi customAtlas. */
    private record CropRect(double x, double y, double w, double h) {}

    private ItemImage() {}

    /** Mengembalikan ikon item dengan ukuran persegi dan rasio tetap. */
    public static synchronized Icon icon(String itemName, int size) {
        int safeSize = Math.max(16, size);
        String normalizedName = normalize(itemName);
        String cacheKey = normalizedName + "@" + safeSize;
        return CACHE.computeIfAbsent(cacheKey,
                ignored -> createIcon(normalizedName, safeSize));
    }

    private static Icon createIcon(String itemName, int size) {
        try {
            BufferedImage tile = extractCustomTile(itemName);
            if (tile == null) {
                tile = extractMainAtlasTile(itemName);
            }
            return new ImageIcon(scalePixelArt(makeBlackTransparent(tile), size));
        } catch (IOException | RuntimeException ex) {
            System.err.println("Gagal memuat ikon item '" + itemName + "': " + ex.getMessage());
            return new ImageIcon(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB));
        }
    }

    private static BufferedImage extractCustomTile(String itemName) throws IOException {
        if (itemName.equals("kapak batu")) {
            return createStoneAxeTile();
        }

        CropRect rect = CUSTOM_CROPS.get(itemName);
        if (rect == null) {
            return null;
        }

        BufferedImage source = loadCustomAtlas();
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

    /** Kapak pixel art buatan Java; atlas lama mengarahkannya ke ikon inti naga berbentuk orb. */
    private static BufferedImage createStoneAxeTile() {
        BufferedImage tile = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tile.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Polygon handle = new Polygon(
                new int[]{4, 7, 27, 24},
                new int[]{24, 28, 10, 7},
                4
        );
        g.setColor(new java.awt.Color(0x4C2A20));
        g.fillPolygon(handle);
        Polygon wood = new Polygon(
                new int[]{5, 7, 25, 23},
                new int[]{24, 26, 10, 8},
                4
        );
        g.setColor(new java.awt.Color(0x9B5E35));
        g.fillPolygon(wood);
        g.setColor(new java.awt.Color(0xD08B52));
        g.drawLine(7, 23, 21, 10);
        g.setColor(new java.awt.Color(0x5B3527));
        g.fillRect(4, 23, 5, 5);

        Polygon headOutline = new Polygon(
                new int[]{14, 15, 18, 19, 23, 28, 30, 30, 27, 25, 21, 17},
                new int[]{13, 10, 8, 5, 3, 4, 7, 11, 15, 17, 17, 15},
                12
        );
        g.setColor(new java.awt.Color(0x303746));
        g.fillPolygon(headOutline);
        Polygon stone = new Polygon(
                new int[]{16, 17, 20, 21, 24, 28, 29, 27, 24, 20, 17},
                new int[]{12, 9, 7, 5, 4, 5, 8, 13, 15, 15, 14},
                11
        );
        g.setColor(new java.awt.Color(0x8792A2));
        g.fillPolygon(stone);
        Polygon edge = new Polygon(
                new int[]{24, 28, 29, 27, 24, 22},
                new int[]{4, 5, 8, 13, 15, 10},
                6
        );
        g.setColor(new java.awt.Color(0xD4D9E0));
        g.fillPolygon(edge);
        g.setColor(new java.awt.Color(0x647083));
        g.fillPolygon(new Polygon(
                new int[]{16, 19, 22, 21, 18},
                new int[]{12, 9, 10, 14, 14},
                5
        ));
        g.dispose();
        return tile;
    }

    private static BufferedImage extractMainAtlasTile(String itemName) throws IOException {
        int index = ITEM_INDEX.getOrDefault(itemName, 36);
        BufferedImage source = loadAtlas();

        int totalCells = ATLAS_COLUMNS * ATLAS_ROWS;
        if (index < 0 || index >= totalCells) {
            throw new IOException("Indeks ikon di luar rentang grid 6x9: " + index);
        }

        int row = index / ATLAS_COLUMNS;
        int column = index % ATLAS_COLUMNS;

        int cellW = Math.max(1, source.getWidth() / ATLAS_COLUMNS);
        int cellH = Math.max(1, source.getHeight() / ATLAS_ROWS);
        int x = column * cellW;
        int y = row * cellH;
        int w = (column == ATLAS_COLUMNS - 1) ? (source.getWidth() - x) : cellW;
        int h = (row == ATLAS_ROWS - 1) ? (source.getHeight() - y) : cellH;

        return source.getSubimage(x, y, Math.max(1, w), Math.max(1, h));
    }

    private static BufferedImage loadAtlas() throws IOException {
        if (atlas != null) {
            return atlas;
        }

        try (var input = ItemImage.class.getResourceAsStream(ATLAS_PATH)) {
            if (input == null) {
                throw new IOException("Atlas item tidak ditemukan: " + ATLAS_PATH);
            }

            atlas = ImageIO.read(input);
            if (atlas == null) {
                throw new IOException("Format atlas item tidak valid.");
            }
            if (atlas.getWidth() < ATLAS_COLUMNS || atlas.getHeight() < ATLAS_ROWS) {
                throw new IOException("Ukuran atlas terlalu kecil untuk grid ikon 6 x 9.");
            }
            return atlas;
        }
    }

    private static BufferedImage loadCustomAtlas() throws IOException {
        if (customAtlas != null) {
            return customAtlas;
        }

        try (var input = ItemImage.class.getResourceAsStream(CUSTOM_ATLAS_PATH)) {
            if (input == null) {
                throw new IOException("Custom atlas item tidak ditemukan: " + CUSTOM_ATLAS_PATH);
            }

            customAtlas = ImageIO.read(input);
            if (customAtlas == null) {
                throw new IOException("Format custom atlas item tidak valid.");
            }
            return customAtlas;
        }
    }

    private static BufferedImage makeBlackTransparent(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int argb = source.getRGB(px, py);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                int maxChannel = Math.max(r, Math.max(g, b));

                if (maxChannel <= 14) {
                    out.setRGB(px, py, 0x00000000);
                } else if (maxChannel < 34) {
                    int alpha = (maxChannel - 14) * 255 / 20;
                    out.setRGB(px, py, (alpha << 24) | (r << 16) | (g << 8) | b);
                } else {
                    out.setRGB(px, py, 0xFF000000 | (r << 16) | (g << 8) | b);
                }
            }
        }
        return out;
    }

    private static BufferedImage scalePixelArt(BufferedImage source, int size) {
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

        double scale = Math.min((double) size / source.getWidth(), (double) size / source.getHeight());
        int drawW = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int drawH = Math.max(1, (int) Math.round(source.getHeight() * scale));
        int offsetX = (size - drawW) / 2;
        int offsetY = (size - drawH) / 2;

        graphics.drawImage(source, offsetX, offsetY, drawW, drawH, null);
        graphics.dispose();
        return scaled;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static Map<String, CropRect> createCustomCropMap() {
        Map<String, CropRect> map = new HashMap<>();

        // Baris 1
        putCustom(map, cell(0, 0), "Tombak Kayu");
        putCustom(map, cell(1, 0), "Tombak Prajurit");
        putCustom(map, cell(2, 0), "Belati Bayangan");
        putCustom(map, cell(3, 0), "Tongkat Ranting");

        // Baris 2
        putCustom(map, cell(0, 1), "Tongkat Kristal");
        putCustom(map, cell(1, 1), "Sepatu Kulit");
        putCustom(map, cell(2, 1), "Sepatu Besi");
        putCustom(map, cell(3, 1), "Sepatu Angin");

        // Baris 3
        putCustom(map, cell(0, 2), "Ikan Bakar");
        putCustom(map, cell(1, 2), "Sup Jamur");
        putCustom(map, cell(2, 2), "Pesta Raja");
        putCustom(map, cell(3, 2), "Kulit Slime");

        // Baris 4
        putCustom(map, cell(0, 3), "Kulit Goblin");
        putCustom(map, cell(1, 3), "Taring Serigala");
        putCustom(map, cell(2, 3), "Jamur Hutan");
        putCustom(map, cell(3, 3), "Tanaman Herbal");

        // Baris 5 (foto tambahan)
        putCustom(map, cell(0, 4), "Sutra Laba-laba");
        putCustom(map, cell(1, 4), "Kapak Perang");
        putCustom(map, cell(2, 4), "Kulit Orc");
        putCustom(map, cell(3, 4), "Bijih Perak");

        return Map.copyOf(map);
    }

    /** Sel pada grid atlas kustom (CUSTOM_COLUMNS x CUSTOM_ROWS), dihitung sebagai pecahan 0.0 - 1.0. */
    private static CropRect cell(int column, int row) {
        return new CropRect(
                (double) column / CUSTOM_COLUMNS, (double) row / CUSTOM_ROWS,
                1.0 / CUSTOM_COLUMNS, 1.0 / CUSTOM_ROWS);
    }

    private static void putCustom(Map<String, CropRect> map, CropRect rect, String... names) {
        for (String name : names) {
            map.put(normalize(name), rect);
        }
    }

    private static Map<String, Integer> createItemMap() {
        Map<String, Integer> map = new HashMap<>();

        // Senjata.
        put(map, 0, "Pedang Kayu");
        put(map, 1, "Pedang Besi");
        put(map, 3, "Pedang Goblin");
        put(map, 2, "Pedang Baja");
        put(map, 4, "Pedang Naga");
        put(map, 5, "Belati Karat");
        put(map, 7, "Busur Pendek");
        put(map, 8, "Busur Elf");

        // Armor dan perlengkapan.
        put(map, 9, "Topi Kulit");
        put(map, 10, "Helm Besi");
        put(map, 12, "Helm Baja");
        put(map, 16, "Baju Kulit");
        put(map, 13, "Zirah Besi");
        put(map, 17, "Zirah Baja");

        // Makanan dan potion.
        put(map, 34, "Roti");
        put(map, 33, "Apel");
        put(map, 32, "Daging Panggang");
        put(map, 27, "Potion Kecil");
        put(map, 28, "Potion Besar");
        put(map, 30, "Elixir Agung");

        // Material crafting.
        put(map, 48, "Besi");
        put(map, 49, "Kayu");
        put(map, 50, "Batu");
        put(map, 44, "Tulang Kerangka");
        put(map, 51, "Permata Biru");
        put(map, 46, "Inti Naga");

        return Map.copyOf(map);
    }

    private static void put(Map<String, Integer> map, int index, String... names) {
        for (String name : names) {
            map.put(normalize(name), index);
        }
    }
}