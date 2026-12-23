package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

// Welche Items am Boden vergroessert werden
public final class ItemScale {
    private static final Set<String> SELECTED = new LinkedHashSet<>();

    private ItemScale() {}

    public static boolean isSelected(String id) {
        return SELECTED.contains(id);
    }

    // nichts ausgewaehlt = alle Items
    public static boolean applies(ItemStack stack) {
        return SELECTED.isEmpty() || SELECTED.contains(DropGuard.id(stack));
    }

    public static int count() {
        return SELECTED.size();
    }

    public static ItemStack preview() {
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (item != Items.AIR && SELECTED.contains(DropGuard.id(stack))) return stack;
        }
        return new ItemStack(Items.DIAMOND_SWORD);
    }

    public static void toggle(String id) {
        if (!SELECTED.remove(id)) SELECTED.add(id);
        save();
    }

    public static void clear() {
        SELECTED.clear();
        save();
    }

    public static void load() {
        if (!Files.exists(file())) return;
        try {
            SELECTED.addAll(Files.readAllLines(file()));
        } catch (IOException e) {
            SELECTED.clear();
        }
    }

    private static void save() {
        try {
            Files.write(file(), SELECTED);
        } catch (IOException e) {
            DropGuard.warn("Item Scale konnte nicht gespeichert werden");
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_itemscale.txt");
    }
}
