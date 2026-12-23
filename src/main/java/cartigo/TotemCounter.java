package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

// Merkt sich pro Spieler die Zeitpunkte seiner Totem-Pops
public final class TotemCounter {
    public static final String[] MODES = {"Dieser Kampf", "Letzte 20 Min", "Seit Reset"};
    public static final String[] SIZES = {"Klein", "Normal", "Gross"};
    private static final long FIGHT_PAUSE = 60_000L; // 60 s ohne Pop = neuer Kampf
    private static final long WINDOW = 20 * 60_000L;

    public static int mode = 0;
    public static int size = 1;
    private static final Map<UUID, List<Long>> POPS = new HashMap<>();
    private static Object world;

    static {
        load();
    }

    private TotemCounter() {}

    public static void pop(UUID player) {
        count(player); // alte Eintraege zuerst wegwerfen
        POPS.computeIfAbsent(player, k -> new ArrayList<>()).add(System.currentTimeMillis());
    }

    public static void death(UUID player) {
        if (mode == 0) POPS.remove(player);
    }

    public static void resetAll() {
        POPS.clear();
    }

    public static int count(UUID player) {
        List<Long> times = POPS.get(player);
        if (times == null || times.isEmpty()) return 0;
        long now = System.currentTimeMillis();
        if (mode == 0 && now - times.get(times.size() - 1) > FIGHT_PAUSE) times.clear();
        if (mode == 1) times.removeIf(t -> now - t > WINDOW);
        return times.size();
    }

    public static void tick(Object level) {
        if (level != world) {
            world = level;
            if (mode == 0) POPS.clear();
        }
    }

    // Text ueber dem Kopf
    public static String label(int pops) {
        if (size == 2) return " §c§l-" + pops + " TOTEMS";
        if (size == 1) return " §c-" + pops;
        StringBuilder small = new StringBuilder(" §c⁻");
        for (char c : String.valueOf(pops).toCharArray()) {
            small.append("⁰¹²³⁴⁵⁶⁷⁸⁹".charAt(c - '0'));
        }
        return small.toString();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_totem.properties");
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("mode", String.valueOf(mode));
        p.setProperty("size", String.valueOf(size));
        try (var out = Files.newOutputStream(file())) {
            p.store(out, "Cartigo Totem-Counter");
        } catch (IOException e) {
            // dann gilt die Einstellung nur bis zum Neustart
        }
    }

    private static void load() {
        if (!Files.exists(file())) return;
        try (var in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            mode = Math.floorMod(Integer.parseInt(p.getProperty("mode", "0")), MODES.length);
            size = Math.floorMod(Integer.parseInt(p.getProperty("size", "1")), SIZES.length);
        } catch (IOException | NumberFormatException e) {
            // kaputte Datei: Standardwerte
        }
    }
}
