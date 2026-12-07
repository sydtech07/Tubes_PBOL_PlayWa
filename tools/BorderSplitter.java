package tools;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Utilitas opsional untuk memotong sprite sheet border menjadi file PNG.
 * Jalankan dari root project; folder input/output dapat diubah lewat argumen.
 */
public final class BorderSplitter {
    private static final String[] NAMES = {
            "rusty_oak", "copper_vanguard", "lapis_sentinel", "forest_ranger",
            "crimson_ember", "frost_ward", "void_shadow", "aether_glow",
            "dragon_scale", "celestial_rgb"
    };

    private static final int[][] COORDINATES = {
            {0, 0}, {1, 0}, {2, 0}, {3, 0},
            {0, 1}, {2, 1}, {0, 2}, {1, 2},
            {2, 2}, {3, 2}
    };

    private BorderSplitter() {}

    public static void main(String[] args) throws IOException {
        if (args.length > 2) {
            throw new IllegalArgumentException(
                    "Penggunaan: tools.BorderSplitter [file-raw-borders.jpg] [folder-output]"
            );
        }

        Path defaultFolder = Path.of("src", "main", "resources", "images", "borders");
        Path input = args.length >= 1 ? Path.of(args[0]) : defaultFolder.resolve("raw_borders.jpg");
        Path outputFolder = args.length >= 2 ? Path.of(args[1]) : defaultFolder;
        if (!Files.isRegularFile(input)) {
            throw new IOException("Sprite sheet tidak ditemukan: " + input.toAbsolutePath());
        }

        BufferedImage sheet = ImageIO.read(input.toFile());
        if (sheet == null) {
            throw new IOException("File bukan gambar yang didukung: " + input.toAbsolutePath());
        }
        Files.createDirectories(outputFolder);

        int cellWidth = sheet.getWidth() / 4;
        int cellHeight = sheet.getHeight() / 3;
        for (int i = 0; i < NAMES.length; i++) {
            int cellX = COORDINATES[i][0] * cellWidth;
            int cellY = COORDINATES[i][1] * cellHeight;
            int size = (int) (Math.min(cellWidth, cellHeight) * 0.65);
            int startX = cellX + (cellWidth - size) / 2;
            int startY = cellY + (int) (cellHeight * 0.11);

            BufferedImage cropped = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = cropped.createGraphics();
            try {
                graphics.drawImage(sheet, 0, 0, size, size,
                        startX, startY, startX + size, startY + size, null);
            } finally {
                graphics.dispose();
            }
            makeTransparent(cropped);

            Path destination = outputFolder.resolve(NAMES[i] + ".png");
            if (!ImageIO.write(cropped, "png", destination.toFile())) {
                throw new IOException("Tidak ada writer PNG untuk " + destination);
            }
            System.out.println("Berhasil dibuat: " + destination);
        }
    }

    private static void makeTransparent(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int innerMin = (int) (width * 0.24);
        int innerMax = (int) (width * 0.76);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                if (red < 20 && green < 20 && blue < 20) {
                    image.setRGB(x, y, 0x00000000);
                    continue;
                }

                boolean innerArea = x > innerMin && x < innerMax
                        && y > innerMin && y < innerMax;
                boolean grayChecker = Math.abs(red - green) < 12
                        && Math.abs(green - blue) < 12 && red < 115;
                if (innerArea && grayChecker) {
                    image.setRGB(x, y, 0x00000000);
                }
            }
        }
    }
}
