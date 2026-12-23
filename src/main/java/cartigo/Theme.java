package cartigo;

import net.minecraft.client.gui.GuiGraphics;

// Gemeinsames Aussehen aller Menues
public final class Theme {
    private static final String[] HAT = {
        "......RRRR....",
        "....RRRRRRR...",
        "...DRRRRRRRWW.",
        "..DRRRRRRR.WWW",
        "..DRRRRRRR.WWW",
        ".WWWWWWWWWW.W.",
        "WWWWWWWWWWWW..",
    };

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

    public static void card(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean selected) {
        box(g, x, y, w, h, hover ? 0x66D9404A : 0x55000000);
        outline(g, x, y, w, h, selected ? 0xFFFFD35C : hover ? 0xFFFFFFFF : 0x55FFFFFF);
    }

    private static void hat(GuiGraphics g, int x0, int y0, int s, boolean mirror) {
        for (int y = 0; y < HAT.length; y++) {
            for (int x = 0; x < HAT[y].length(); x++) {
                char c = HAT[y].charAt(mirror ? HAT[y].length() - 1 - x : x);
                if (c == '.') continue;
                int color = c == 'R' ? 0xFFD7202C : c == 'D' ? 0xFF97101D : 0xFFFAFAFA;
                g.fill(x0 + x * s, y0 + y * s, x0 + (x + 1) * s, y0 + (y + 1) * s, color);
            }
        }
    }

    // Halbtransparentes Fenster mit Schnee und Muetzen
    public static void window(GuiGraphics g, int left, int top, int w, int h) {
        box(g, left, top, w, h, 0x800E2A1C);
        box(g, left, top, w, 26, 0x99A81E2A);
        outline(g, left, top, w, h, 0x99FFFFFF);
        long time = System.currentTimeMillis();
        for (int i = 0; i < 55; i++) {
            int x = left + 3 + (i * 79) % (w - 8);
            int y = top + 28 + (int) ((time / (30 + i % 5 * 9) + i * 53) % (h - 32));
            int size = i % 4 == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, 0xAAFFFFFF);
        }
        hat(g, left - 16, top - 12, 3, true);
        hat(g, left + w - 26, top - 12, 3, false);
    }
}
