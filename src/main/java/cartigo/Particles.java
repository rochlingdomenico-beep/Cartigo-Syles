package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

// Welche Partikel ausgeblendet werden
public final class Particles {
    public static final String[] NAMES = {"Explosion", "Crit", "Sweep", "Totem-Pop", "Wasser", "Feuer", "Potion-Effekt"};
    private static final List<Set<String>> GROUPS = List.of(
        Set.of("explosion", "explosion_emitter", "poof", "gust", "gust_emitter_large", "gust_emitter_small"),
        Set.of("crit", "enchanted_hit"),
        Set.of("sweep_attack"),
        Set.of("totem_of_undying"),
        Set.of("splash", "bubble", "bubble_pop", "bubble_column_up", "current_down", "underwater", "rain",
            "fishing", "dripping_water", "falling_water", "dripping_dripstone_water", "falling_dripstone_water"),
        Set.of("flame", "small_flame", "soul_fire_flame", "lava"),
        Set.of("entity_effect", "effect", "instant_effect", "witch"));
    private static final Set<Integer> OFF = new HashSet<>();

    static {
        load();
    }

    private Particles() {}

    public static boolean isOff(int group) {
        return OFF.contains(group);
    }

    public static boolean hidden(String particle) {
        for (int i : OFF) {
            if (GROUPS.get(i).contains(particle)) return true;
        }
        return false;
    }

    static void toggle(int group) {
        if (!OFF.remove(group)) OFF.add(group);
        save();
    }

    static void all(boolean on) {
        OFF.clear();
        if (!on) for (int i = 0; i < NAMES.length; i++) OFF.add(i);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_particles.txt");
    }

    private static void save() {
        try {
            Files.write(file(), OFF.stream().map(String::valueOf).toList());
        } catch (IOException e) {
            // dann gilt die Auswahl nur bis zum Neustart
        }
    }

    private static void load() {
        if (!Files.exists(file())) return;
        try {
            for (String line : Files.readAllLines(file())) {
                int i = Integer.parseInt(line.trim());
                if (i >= 0 && i < NAMES.length) OFF.add(i);
            }
        } catch (IOException | NumberFormatException e) {
            OFF.clear();
        }
    }
}
