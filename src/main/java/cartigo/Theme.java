package cartigo;

import net.minecraft.client.gui.GuiGraphics;

// Gemeinsames Aussehen aller Menues: blaues Winter-Design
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
        if (hover) outline(g, x - 1, y - 1, w + 2, h + 2, 0x665FD0FF); // Eis-Leuchten
        box(g, x, y, w, h, selected ? 0xCC1F6FD0 : hover ? 0xCC2458A8 : 0x99102A55);
        g.fill(x + 3, y + 1, x + w - 3, y + h / 3, 0x18FFFFFF);
        outline(g, x, y, w, h, selected ? 0xFF8FE9FF : hover ? 0xFFFFFFFF : 0x885FA8E8);
        g.fill(x + 3, y, x + w - 3, y + 1, 0xCCEAF7FF); // Schneekante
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

    private static void snow(GuiGraphics g, int left, int top, int w, int h, int count, int color) {
        long time = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            double sway = Math.sin(time / 900.0 + i) * 4;
            int x = left + 6 + (int) Math.floorMod((long) (i * 79 + sway), (long) Math.max(1, w - 12));
            int y = top + 3 + (int) ((time / (28 + i % 5 * 11) + i * 53L) % Math.max(1, h - 6));
            flake(g, x, y, i % 9 == 0 ? 2 : i % 3 == 0 ? 1 : 0, color);
        }
    }

    // Winterfenster: Schnee ueberall, Eiszapfen, Schneehaufen und Muetzen
    public static void window(GuiGraphics g, int left, int top, int w, int h) {
        snow(g, 0, 0, g.guiWidth(), g.guiHeight(), 90, 0x88DDEEFF);
        outline(g, left - 2, top - 2, w + 4, h + 4, 0x555FD0FF);
        box(g, left, top, w, h, 0xE0071633);
        g.fillGradient(left + 1, top + 27, left + w - 1, top + h - 2, 0x551E5FB0, 0x22081A3C);
        g.fillGradient(left + 2, top + 1, left + w - 2, top + 26, 0xFF2E86E0, 0xFF12408C);
        g.fill(left + 2, top + 26, left + w - 2, top + 27, 0xFFBFE8FF);
        outline(g, left, top, w, h, 0xFF8FD4FF);
        for (int i = 0; i < (w - 40) / 13; i++) { // Eiszapfen
            int x = left + 22 + i * 13;
            int len = 3 + (i * 7) % 6;
            g.fill(x, top + 27, x + 3, top + 27 + len / 2, 0x99CFEFFF);
            g.fill(x + 1, top + 27 + len / 2, x + 2, top + 27 + len, 0x99CFEFFF);
        }
        snow(g, left, top + 28, w, h - 34, 45, 0x99FFFFFF);
        for (int x = left + 2; x < left + w - 2; x += 2) { // Schneehaufen unten
            int lift = 3 + (int) (Math.sin(x / 17.0) * 2 + Math.sin(x / 7.0));
            g.fill(x, top + h - lift, x + 2, top + h - 1, 0xEEF2FAFF);
        }
        hat(g, left - 16, top - 12, 3, true);
        hat(g, left + w - 26, top - 12, 3, false);
    }
}
