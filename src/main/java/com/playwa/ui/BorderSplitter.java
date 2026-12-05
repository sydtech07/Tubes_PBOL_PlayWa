package com.playwa.ui;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class BorderSplitter {
    public static void main(String[] args) throws Exception {
        File dir = new File("D:\\Semester 3\\PBOL\\PROJECT BASED\\playwaswing\\playwa\\src\\main\\resources\\images\\borders");
        File inputFile = new File(dir, "raw_borders.jpg");
        BufferedImage sheet = ImageIO.read(inputFile);

        String[] names = {
                "rusty_oak", "copper_vanguard", "lapis_sentinel", "forest_ranger",
                "crimson_ember", "frost_ward", "void_shadow", "aether_glow",
                "dragon_scale", "celestial_rgb"
        };
        int[][] coords = {
                {0, 0}, {1, 0}, {2, 0}, {3, 0},
                {0, 1}, {2, 1}, {0, 2}, {1, 2},
                {2, 2}, {3, 2}
        };

        int cols = 4, rows = 3;
        int cellW = sheet.getWidth() / cols;
        int cellH = sheet.getHeight() / rows;

        for (int i = 0; i < names.length; i++) {
            int cx = coords[i][0] * cellW;
            int cy = coords[i][1] * cellH;

            int size = (int) (Math.min(cellW, cellH) * 0.65);
            int startX = cx + (cellW - size) / 2;
            int startY = cy + (int) (cellH * 0.11);

            BufferedImage cropped = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = cropped.createGraphics();
            g.drawImage(sheet, 0, 0, size, size, startX, startY, startX + size, startY + size, null);
            g.dispose();

            makeTransparent(cropped);
            ImageIO.write(cropped, "png", new File(dir, names[i] + ".png"));
            System.out.println("Berhasil dibuat: " + names[i] + ".png");
        }
    }

    private static void makeTransparent(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int innerMin = (int) (w * 0.24);
        int innerMax = (int) (w * 0.76);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Hapus latar hitam pekat di luar bingkai
                if (r < 20 && g < 20 && b < 20) {
                    img.setRGB(x, y, 0x00000000);
                    continue;
                }

                // Hapus kotak checkerboard abu-abu di bagian tengah foto profil
                if (x > innerMin && x < innerMax && y > innerMin && y < innerMax) {
                    boolean isGray = Math.abs(r - g) < 12 && Math.abs(g - b) < 12 && r < 115;
                    if (isGray) {
                        img.setRGB(x, y, 0x00000000);
                    }
                }
            }
        }
    }
}