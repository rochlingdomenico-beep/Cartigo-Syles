package cartigo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PvpScreen extends Screen {
    private final StyleScreen parent;
    private final List<Tile> tiles = new ArrayList<>();

    private record Tile(int x, int y, int w, int h, String label, int swatch, boolean selected) {}

    public PvpScreen(StyleScreen parent) {
        super(Component.literal("PvP-Settings"));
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
        int cy = height / 2;
        row(cy - 78, "Feuer-Höhe", PvpSettings.fireHeight, 0, 100, v -> PvpSettings.fireHeight = v);
        row(cy - 54, "Schild-Höhe", PvpSettings.shieldHeight, 0, 100, v -> PvpSettings.shieldHeight = v);
        row(cy - 30, "Totem-Höhe", PvpSettings.totemHeight, 0, 100, v -> PvpSettings.totemHeight = v);
        row(cy - 6, "Totem-Pop", PvpSettings.popSize, 10, 150, v -> PvpSettings.popSize = v);
        for (int i = 0; i < PvpSettings.FIRE_NAMES.length; i++) {
            int n = i;
            tile(cx - 164 + (i % 4) * 56, cy + 34 + (i / 4) * 22, 54, 20, PvpSettings.FIRE_NAMES[i],
                PvpSettings.FIRE_RGB[i], i == PvpSettings.fireColor, () -> {
                    PvpSettings.fireColor = n;
                    changed();
                });
        }
        tile(cx - 164, cy + 84, 110, 20, "Alles normal", 0, false, () -> {
            PvpSettings.fireHeight = 100;
            PvpSettings.shieldHeight = 100;
            PvpSettings.totemHeight = 100;
            PvpSettings.popSize = 100;
            PvpSettings.fireColor = 0;
            changed();
        });
        tile(cx - 50, cy + 84, 110, 20, "Farbe anwenden", 0, false, () -> parent.apply());
        tile(cx + 64, cy + 84, 100, 20, "Zurück", 0, false, this::onClose);
    }

    private void changed() {
        PvpSettings.save();
        rebuildWidgets();
    }

    private void row(int y, String name, int value, int min, int max, IntConsumer set) {
        int x = width / 2 - 164;
        tile(x, y, 24, 20, "-", 0, false, () -> { set.accept(Math.max(min, value - 10)); changed(); });
        tile(x + 26, y, 168, 20, name + ": " + value + "%", 0, false, () -> {});
        tile(x + 196, y, 24, 20, "+", 0, false, () -> { set.accept(Math.min(max, value + 10)); changed(); });
    }

    private void tile(int x, int y, int w, int h, String label, int swatch, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, swatch, selected));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        int top = cy - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lPvP-Settings", cx, top + 9, 0xFFFFFFFF);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            if (t.swatch != 0) Theme.box(g, t.x + 4, t.y + t.h - 4, t.w - 8, 2, t.swatch);
            g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
        }
        // kleine Vorschau: so sitzt alles auf dem Bildschirm
        int px = cx + 66;
        int py = cy - 78;
        Theme.box(g, px, py, 98, 92, 0xFF26303F);
        int bottom = py + 92;
        int fire = 8 + PvpSettings.fireHeight * 36 / 100;
        for (int i = 0; i < 14; i++) {
            int h = Math.max(4, fire - (i * 7 % 13));
            Theme.box(g, px + i * 7, bottom - h, 7, h, (PvpSettings.FIRE_RGB[PvpSettings.fireColor] & 0x00FFFFFF) | 0x99000000);
        }
        g.renderItem(new ItemStack(Items.SHIELD), px + 14, bottom - 18 - PvpSettings.shieldHeight * 36 / 100);
        g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), px + 68, bottom - 18 - PvpSettings.totemHeight * 36 / 100);
        g.pose().pushMatrix();
        g.pose().translate(px + 49, py + 26);
        g.pose().scale(PvpSettings.popScale() * 2.0F, PvpSettings.popScale() * 2.0F);
        g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), -8, -8);
        g.pose().popMatrix();
    }
}
