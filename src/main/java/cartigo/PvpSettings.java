package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;

public final class PvpSettings {
    public static final String[] FIRE_NAMES = {"Normal", "Lila", "Tuerkis", "Rot", "Gruen", "Pink", "Blau", "Weiss"};
    public static final int[] FIRE_RGB = {0xFFF08A20, 0xFF9B4DE0, 0xFF2FD6CF, 0xFFD93636, 0xFF3FD14A,
        0xFFE84FB0, 0xFF3A7BFF, 0xFFE8E8E8};

    // alles in Prozent, 100 = wie normales Minecraft
    public static int fireHeight = 100;
    public static int shieldHeight = 100;
    public static int totemHeight = 100;
    public static int popSize = 100;
    public static int fireColor = 0;

    static {
        load();
    }

    private PvpSettings() {}

    public static float fireOffset() {
        return (fireHeight - 100) / 100.0F * 0.6F;
    }

    public static float shieldOffset() {
        return (shieldHeight - 100) / 100.0F * 0.5F;
    }

    public static float totemOffset() {
        return (totemHeight - 100) / 100.0F * 0.5F;
    }

    public static float popScale() {
        return popSize / 100.0F;
    }

    // Schreibt das gefaerbte Feuer in das Pack der Mod
    static void writeFire(Path root) throws IOException {
        Path dir = root.resolve("assets/minecraft/textures/block");
        for (String name : new String[] {"fire_0.png", "fire_1.png"}) {
            Path file = dir.resolve(name);
            Path meta = dir.resolve(name + ".mcmeta");
            Files.deleteIfExists(file);
            Files.deleteIfExists(meta);
            if (fireColor == 0) continue;
            Files.createDirectories(dir);
            try (InputStream in = net.minecraft.client.Minecraft.class
                    .getResourceAsStream("/assets/minecraft/textures/block/" + name)) {
                if (in == null) throw new IOException("Feuer-Textur fehlt");
                try (NativeImage img = NativeImage.read(in)) {
                    for (int y = 0; y < img.getHeight(); y++) {
                        for (int x = 0; x < img.getWidth(); x++) {
                            img.setPixel(x, y, tint(img.getPixel(x, y), FIRE_RGB[fireColor]));
                        }
                    }
                    img.writeToFile(file);
                }
            }
            Files.writeString(meta, "{\"animation\":{}}");
        }
    }

    private static int tint(int pixel, int color) {
        int r = (pixel >> 16) & 255;
        int g = (pixel >> 8) & 255;
        int b = pixel & 255;
        double light = Math.max(r, Math.max(g, b)) / 255.0;
        double white = Math.max(0, g / 255.0 - 0.6) * 1.6; // helle Kerne bleiben hell
        int result = pixel & 0xFF000000;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double c = ((color >> shift) & 255) * light;
            c = c + (255 - c) * white;
            result |= ((int) Math.min(255, c)) << shift;
        }
        return result;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_pvp.properties");
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("fireHeight", String.valueOf(fireHeight));
        p.setProperty("shieldHeight", String.valueOf(shieldHeight));
        p.setProperty("totemHeight", String.valueOf(totemHeight));
        p.setProperty("popSize", String.valueOf(popSize));
        p.setProperty("fireColor", String.valueOf(fireColor));
        try (var out = Files.newOutputStream(file())) {
            p.store(out, "Cartigo PvP");
        } catch (IOException e) {
            // Einstellungen bleiben dann nur bis zum Neustart
        }
    }

    private static void load() {
        if (!Files.exists(file())) return;
        try (var in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            fireHeight = Integer.parseInt(p.getProperty("fireHeight", "100"));
            shieldHeight = Integer.parseInt(p.getProperty("shieldHeight", "100"));
            totemHeight = Integer.parseInt(p.getProperty("totemHeight", "100"));
            popSize = Integer.parseInt(p.getProperty("popSize", "100"));
            fireColor = Math.floorMod(Integer.parseInt(p.getProperty("fireColor", "0")), FIRE_NAMES.length);
        } catch (IOException | NumberFormatException e) {
            // kaputte Datei: Standardwerte
        }
    }
}
