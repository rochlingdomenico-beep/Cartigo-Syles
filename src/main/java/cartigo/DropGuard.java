package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class DropGuard {
    private static final Set<String> LOCKED = new LinkedHashSet<>();

    private DropGuard() {}

    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static boolean isLocked(ItemStack stack) {
        return !stack.isEmpty() && LOCKED.contains(id(stack));
    }

    public static boolean isLocked(String id) {
        return LOCKED.contains(id);
    }

    public static void toggle(String id) {
        if (!LOCKED.remove(id)) LOCKED.add(id);
        try {
            Files.write(file(), LOCKED);
        } catch (IOException e) {
            warn("Drop Guard konnte nicht gespeichert werden");
        }
    }

    public static void load() {
        if (!Files.exists(file())) return;
        try {
            LOCKED.addAll(Files.readAllLines(file()));
        } catch (IOException e) {
            LOCKED.clear();
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_dropguard.txt");
    }

    public static void warn(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("§c" + text), true);
        }
    }

    // Kleines rotes Schloss
    public static void drawLock(GuiGraphics g, int x, int y, int s) {
        int red = 0xFFE02020;
        g.fill(x + s, y, x + 4 * s, y + s, red);
        g.fill(x + s, y + s, x + 2 * s, y + 3 * s, red);
        g.fill(x + 3 * s, y + s, x + 4 * s, y + 3 * s, red);
        g.fill(x, y + 3 * s, x + 5 * s, y + 6 * s, red);
        g.fill(x + 2 * s, y + 4 * s, x + 3 * s, y + 5 * s, 0xFF400000);
    }

    // sehr kleines Schloss fuer die Hotbar
    private static void smallLock(GuiGraphics g, int x, int y) {
        int red = 0xFFE02020;
        g.fill(x, y, x + 3, y + 1, red);
        g.fill(x, y + 1, x + 1, y + 2, red);
        g.fill(x + 2, y + 1, x + 3, y + 2, red);
        g.fill(x, y + 2, x + 3, y + 4, red);
    }

    public static void drawHotbar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || LOCKED.isEmpty()) return;
        int left = g.guiWidth() / 2 - 90;
        int top = g.guiHeight() - 20;
        for (int i = 0; i < 9; i++) {
            if (isLocked(mc.player.getInventory().getItem(i))) {
                smallLock(g, left + i * 20 + 14, top);
            }
        }
    }
}
