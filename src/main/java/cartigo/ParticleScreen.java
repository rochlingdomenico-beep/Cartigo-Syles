package cartigo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ParticleScreen extends Screen {
    private final Screen parent;
    private final List<Tile> tiles = new ArrayList<>();

    private record Tile(int x, int y, int w, int h, String label, int icon, boolean on) {}

    public ParticleScreen(Screen parent) {
        super(Component.literal("Partikel"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    protected void init() {
        tiles.clear();
        int cx = width / 2;
        int top = height / 2 - 100;
        for (int i = 0; i < Particles.NAMES.length; i++) {
            int n = i;
            boolean on = !Particles.isOff(i);
            tile(cx - 164 + (i % 2) * 166, top + 32 + (i / 2) * 38, 162, 34,
                Particles.NAMES[i] + ": " + (on ? "§aAn" : "§cAus"), i, on,
                () -> { Particles.toggle(n); rebuildWidgets(); });
        }
        tile(cx - 164, top + 188, 106, 20, "Alle an", -1, false, () -> { Particles.all(true); rebuildWidgets(); });
        tile(cx - 53, top + 188, 106, 20, "Alle aus", -1, false, () -> { Particles.all(false); rebuildWidgets(); });
        tile(cx + 58, top + 188, 106, 20, "Zurück", -1, false, this::onClose);
    }

    private void tile(int x, int y, int w, int h, String label, int icon, boolean on, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, icon, on));
    }

    private static ItemStack icon(int i) {
        return new ItemStack(switch (i) {
            case 0 -> Items.TNT;
            case 1 -> Items.DIAMOND_AXE;
            case 2 -> Items.DIAMOND_SWORD;
            case 3 -> Items.TOTEM_OF_UNDYING;
            case 4 -> Items.WATER_BUCKET;
            case 5 -> Items.BLAZE_POWDER;
            default -> Items.SPLASH_POTION;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lPartikel", cx, top + 9, 0xFFFFFFFF);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.on);
            if (t.icon >= 0) {
                Art.item(g, icon(t.icon), t.x + 18, t.y + 17, 1.5F);
                g.drawString(font, t.label, t.x + 36, t.y + 13, 0xFFFFFFFF);
            } else {
                g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
            }
        }
    }
}
