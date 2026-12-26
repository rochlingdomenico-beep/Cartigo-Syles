package cartigo;

import net.minecraft.client.gui.GuiGraphics;

// Gemeinsames Aussehen aller Menues: blaues Winter-Design
public final class Theme {
    private Theme() {}

    // Rechteck mit abgerundeten Ecken
    public static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    // durchsichtige Flaeche wie Milchglas
    public static void card(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean selected) {
        box(g, x, y, w, h, selected ? 0x66FFFFFF : hover ? 0x50FFFFFF : 0x2CFFFFFF);
        if (selected) outline(g, x, y, w, h, 0xCCFFFFFF);
    }

    private static void flake(GuiGraphics g, int x, int y, int size, int color) {
        if (size == 0) {
            g.fill(x, y, x + 1, y + 1, color);
            return;
        }
        g.fill(x - size, y, x + size + 1, y + 1, color);
        g.fill(x, y - size, x + 1, y + size + 1, color);
        if (size > 1) {
            for (int d = -1; d <= 1; d += 2) {
                g.fill(x + d, y + d, x + d + 1, y + d + 1, color);
                g.fill(x + d, y - d, x + d + 1, y - d + 1, color);
            }
        }
    }

    static void snow(GuiGraphics g, int left, int top, int w, int h, int count, int color) {
        long time = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            double sway = Math.sin(time / 900.0 + i) * 4;
            int x = left + 6 + (int) Math.floorMod((long) (i * 79 + sway), (long) Math.max(1, w - 12));
            int y = top + 3 + (int) ((time / (28 + i % 5 * 11) + i * 53L) % Math.max(1, h - 6));
            flake(g, x, y, i % 9 == 0 ? 2 : i % 3 == 0 ? 1 : 0, color);
        }
    }

    // Fenster der Unterseiten: durchsichtig, mit etwas Schnee
    public static void window(GuiGraphics g, int left, int top, int w, int h) {
        snow(g, 0, 0, g.guiWidth(), g.guiHeight(), 50, 0x66FFFFFF);
        box(g, left, top, w, h, 0x55000010);
        box(g, left, top, w, 27, 0x2CFFFFFF);
    }
}
