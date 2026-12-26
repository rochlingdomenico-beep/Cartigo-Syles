package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;

// Neue Farben fuer PvP-Items, gebaut aus den normalen Minecraft-Texturen
public final class ItemLooks {
    public static final String[] KEYS = {"lookApple", "lookPearl", "lookObby", "lookAnchor", "lookSword"};
    public static final String[] ITEMS = {"Goldapfel", "Enderperle", "Obsidian", "Anchor", "Schwert"};
    public static final String[] STYLES = {"Normal", "Eisblau", "Blau", "Lila", "Pink", "Rot", "Grün", "Schnee",
        "Faithful 32x", "Pixel Perfection"};
    private static final int[] RGB = {0, 0x9BE4FF, 0x3C6CFF, 0x9B4DE0, 0xF060B0, 0xE03838, 0x3FD14A, 0, 0, 0};
    private static final String[][] FILES = {
        {"item/golden_apple"},
        {"item/ender_pearl"},
        {"block/obsidian"},
        {"block/respawn_anchor_side0", "block/respawn_anchor_side1", "block/respawn_anchor_side2",
            "block/respawn_anchor_side3", "block/respawn_anchor_side4", "block/respawn_anchor_top",
            "block/respawn_anchor_top_off", "block/respawn_anchor_bottom"},
        {"item/netherite_sword", "item/diamond_sword"},
    };
    private static final Map<String, int[][]> PREVIEWS = new HashMap<>();

    private ItemLooks() {}

    private static InputStream vanilla(String name) {
        return Minecraft.class.getResourceAsStream("/assets/minecraft/textures/" + name);
    }

    static final int FAITHFUL = 8;
    static final int PIXEL = 9;

    // Vorlage: aus einem oeffentlichen Paket oder von Minecraft selbst
    private static InputStream open(int style, String name) {
        if (style == FAITHFUL || style == PIXEL) {
            InputStream in = ItemLooks.class.getResourceAsStream(
                "/public/" + (style == FAITHFUL ? "faithful/" : "pp/") + name);
            if (in != null) return in;
            if (!name.endsWith(".mcmeta")) return vanilla(name);
        }
        return vanilla(name);
    }

    // 16x16 Vorschau aus einer beliebig grossen Textur
    static int[][] thumb(InputStream in) {
        int[][] px = new int[16][16];
        try (in) {
            if (in == null) return px;
            try (NativeImage img = NativeImage.read(in)) {
                int w = img.getWidth();
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) px[y][x] = img.getPixel(x * w / 16, y * w / 16);
                }
            }
        } catch (IOException e) {
            // leere Vorschau
        }
        return px;
    }

    private static int recolor(int p, int style, int x, int y, int width) {
        int a = p >>> 24;
        if (a == 0 || style == 0 || style >= FAITHFUL) return p;
        int r = (p >> 16) & 255;
        int g = (p >> 8) & 255;
        int b = p & 255;
        if (style == 7) { // Schneehaube oben, Rest etwas kuehler
            int edge = 5 + (int) (Math.abs(Math.sin(x * 1.7)) * 3);
            if ((y % width) * 16 / width < edge) {
                int shine = 225 + (x * 7 + y * 3) % 30;
                return a << 24 | shine << 16 | shine << 8 | 255;
            }
            return a << 24 | (r * 7 / 8) << 16 | g << 8 | Math.min(255, b + 30);
        }
        double light = Math.max(r, Math.max(g, b)) / 255.0;
        light = Math.min(1, light * 1.1 + 0.12); // damit die Farbe auch auf Obsidian sichtbar ist
        int c = RGB[style];
        int out = a << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double v = ((c >> shift) & 255) * light + Math.max(0, light - 0.75) * 4 * (255 - ((c >> shift) & 255) * light) * 0.7;
            out |= (int) Math.min(255, v) << shift;
        }
        return out;
    }

    public static int[][] preview(int item) {
        int style = Extra.get(KEYS[item], STYLES.length);
        return PREVIEWS.computeIfAbsent(item + ":" + style, key -> {
            String name = FILES[item][item == 3 ? 4 : 0];
            int[][] px = thumb(open(style, name + ".png"));
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) px[y][x] = recolor(px[y][x], style, x, y, 16);
            }
            return px;
        });
    }

    // in das Cartigo-Paket schreiben
    static void write(Path root) throws IOException {
        Path textures = root.resolve("assets/minecraft/textures");
        for (int i = 0; i < KEYS.length; i++) {
            int style = Extra.get(KEYS[i], STYLES.length);
            for (String name : FILES[i]) {
                Path out = textures.resolve(name + ".png");
                Path meta = textures.resolve(name + ".png.mcmeta");
                Files.deleteIfExists(out);
                Files.deleteIfExists(meta);
                if (style == 0) continue;
                try (InputStream in = open(style, name + ".png")) {
                    if (in == null) continue;
                    try (NativeImage img = NativeImage.read(in);
                         NativeImage made = new NativeImage(img.getWidth(), img.getHeight(), false)) {
                        for (int y = 0; y < img.getHeight(); y++) {
                            for (int x = 0; x < img.getWidth(); x++) {
                                made.setPixel(x, y, recolor(img.getPixel(x, y), style, x, y, img.getWidth()));
                            }
                        }
                        Files.createDirectories(out.getParent());
                        made.writeToFile(out);
                    }
                }
                try (InputStream in = open(style, name + ".png.mcmeta")) {
                    if (in != null) Files.copy(in, meta); // Animation behalten
                }
            }
        }
    }
}
