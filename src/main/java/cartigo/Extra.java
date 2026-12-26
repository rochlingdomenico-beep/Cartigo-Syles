package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

// Einstellungen fuer Kill-Effekte, Cosmetics, Tasten-Anzeige und Item-Designs
public final class Extra {
    private static final Properties P = new Properties();

    static {
        if (Files.exists(file())) {
            try (var in = Files.newInputStream(file())) {
                P.load(in);
            } catch (IOException e) {
                // Standardwerte
            }
        }
    }

    private Extra() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_extra.properties");
    }

    public static int get(String key, int count) {
        try {
            return Math.floorMod(Integer.parseInt(P.getProperty(key, "0")), count);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void set(String key, int value) {
        P.setProperty(key, String.valueOf(value));
        try (var out = Files.newOutputStream(file())) {
            P.store(out, "Cartigo Styles");
        } catch (IOException e) {
            // gilt dann nur bis zum Neustart
        }
    }

    public static void next(String key, int count) {
        set(key, (get(key, count) + 1) % count);
    }
}
