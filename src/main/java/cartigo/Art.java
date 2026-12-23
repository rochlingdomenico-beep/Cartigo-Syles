package cartigo;

import java.io.InputStream;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

// Kleine Bilder fuer die Menues
public final class Art {
    private static int[][] fire; // alle Bilder der Feuer-Animation untereinander
    private static boolean fireTried = false;

    private Art() {}

    public static void item(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.renderItem(stack, -8, -8);
        g.pose().popMatrix();
    }

    private static int mix(int a, int b, double f) {
        int out = 0xFF000000;
        for (int s = 16; s >= 0; s -= 8) {
            out |= (int) (((a >> s) & 255) * (1 - f) + ((b >> s) & 255) * f) << s;
        }
        return out;
    }

    // Farbe eines Punktes in einer kleinen Landschaft (0..w, 0..h)
    private static int landscape(int x, int y, int w, int h) {
        int hill = (int) (h * 0.62 + Math.sin(x * 9.0 / w) * h * 0.08);
        double sx = x - w * 0.8;
        double sy = y - h * 0.22;
        if (sx * sx + sy * sy < h * h * 0.015) return 0xFFFFE27A;          // Sonne
        int tree = (x * 5 / w) * w / 5 + w / 10;                            // Baeume
        if (Math.abs(x - tree) < w / 22 && y > hill - h / 4 && y < hill - h / 12) return 0xFF2E7D32;
        if (Math.abs(x - tree) < w / 90 + 1 && y >= hill - h / 12 && y < hill) return 0xFF6B4423;
        if (y < hill) return mix(0xFF5A9BE8, 0xFFBFE3FF, (double) y / h);
        if (y < hill + h / 10) return (x + y) % 3 == 0 ? 0xFF4C9A35 : 0xFF5DB043;
        return (x * 7 + y * 3) % 5 == 0 ? 0xFF6F4E2F : 0xFF86603A;
    }

    // Gleiche Rechnung wie der Farbfilter im Spiel
    private static int grade(int color, int saturation, int contrast, int brightness) {
        double[] c = {(color >> 16) & 255, (color >> 8) & 255, color & 255};
        for (int i = 0; i < 3; i++) {
            c[i] = (c[i] / 255.0 * (brightness / 100.0) - 0.5) * (contrast / 100.0) + 0.5;
        }
        double gray = 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
        int out = 0xFF000000;
        for (int i = 0; i < 3; i++) {
            double v = gray + (c[i] - gray) * (saturation / 100.0);
            out |= (int) (Math.max(0, Math.min(1, v)) * 255) << (16 - i * 8);
        }
        return out;
    }

    public static void scene(GuiGraphics g, int x0, int y0, int w, int h, int cell,
            int saturation, int contrast, int brightness) {
        int cw = w / cell;
        int ch = h / cell;
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                int color = grade(landscape(x, y, cw, ch), saturation, contrast, brightness);
                g.fill(x0 + x * cell, y0 + y * cell, x0 + (x + 1) * cell, y0 + (y + 1) * cell, color);
            }
        }
    }

    private static void loadFire() {
        if (fireTried) return;
        fireTried = true;
        try (InputStream in = net.minecraft.client.Minecraft.class
                .getResourceAsStream("/assets/minecraft/textures/block/fire_1.png")) {
            if (in == null) return;
            try (NativeImage img = NativeImage.read(in)) {
                int[][] px = new int[img.getHeight()][img.getWidth()];
                for (int y = 0; y < px.length; y++) {
                    for (int x = 0; x < px[y].length; x++) px[y][x] = img.getPixel(x, y);
                }
                fire = px;
            }
        } catch (java.io.IOException e) {
            fire = null;
        }
    }

    // eine Flamme, 16x16 Pixel, mit Animation
    public static void flame(GuiGraphics g, int x0, int y0, int size) {
        loadFire();
        long time = System.currentTimeMillis();
        int frame = fire == null ? 0 : (int) (time / 60 % Math.max(1, fire.length / 16));
        int color = PvpSettings.fireColor;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int p;
                if (fire != null && fire[0].length == 16) {
                    p = fire[frame * 16 + y][x];
                } else {
                    int top = 2 + (int) (Math.abs(Math.sin(x * 1.3 + time / 150.0)) * 7);
                    p = y < top ? 0 : y > 11 ? 0xFFFFE060 : 0xFFF08A20;
                }
                if ((p >>> 24) == 0) continue;
                if (color != 0) p = PvpSettings.tint(p, PvpSettings.FIRE_RGB[color]);
                g.fill(x0 + x * size, y0 + y * size, x0 + (x + 1) * size, y0 + (y + 1) * size, p);
            }
        }
    }
}
