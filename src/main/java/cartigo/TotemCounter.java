package cartigo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Zaehlt gepoppte Totems pro Spieler, bis er stirbt oder die Welt wechselt
public final class TotemCounter {
    private static final Map<UUID, Integer> POPS = new HashMap<>();
    private static Object world;

    private TotemCounter() {}

    public static void pop(UUID player) {
        POPS.merge(player, 1, Integer::sum);
    }

    public static void reset(UUID player) {
        POPS.remove(player);
    }

    public static int count(UUID player) {
        return POPS.getOrDefault(player, 0);
    }

    public static void tick(Object level) {
        if (level != world) {
            world = level;
            POPS.clear();
        }
    }
}
