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
        int x = width / 2 - 160;
        int top = height / 2 - 100;
        row(x, top + 116, "Feuer", PvpSettings.fireHeight, 0, 100, v -> PvpSettings.fireHeight = v);
        row(x + 162, top + 116, "Schild", PvpSettings.shieldHeight, 0, 100, v -> PvpSettings.shieldHeight = v);
        row(x, top + 140, "Totem", PvpSettings.totemHeight, 0, 100, v -> PvpSettings.totemHeight = v);
        row(x + 162, top + 140, "Totem-Pop", PvpSettings.popSize, 10, 150, v -> PvpSettings.popSize = v);
        for (int i = 0; i < PvpSettings.FIRE_NAMES.length; i++) {
            int n = i;
            tile(x + i * 40, top + 166, 38, 18, "", PvpSettings.FIRE_RGB[i], i == PvpSettings.fireColor, () -> {
                PvpSettings.fireColor = n;
                changed();
            });
        }
        tile(x, top + 189, 77, 20, "Alles normal", 0, false, () -> {
            PvpSettings.fireHeight = 100;
            PvpSettings.shieldHeight = 100;
            PvpSettings.totemHeight = 100;
            PvpSettings.popSize = 100;
            PvpSettings.fireColor = 0;
            changed();
        });
        tile(x + 81, top + 189, 77, 20, "Anwenden", 0, false, () -> parent.apply());
        tile(x + 162, top + 189, 77, 20, "§lPartikel", 0, false,
            () -> minecraft.setScreen(new ParticleScreen(this)));
        tile(x + 243, top + 189, 77, 20, "Zurück", 0, false, this::onClose);
    }

    private void changed() {
        PvpSettings.save();
        rebuildWidgets();
    }

    private void row(int x, int y, String name, int value, int min, int max, IntConsumer set) {
        tile(x, y, 22, 22, "-", 0, false, () -> { set.accept(Math.max(min, value - 10)); changed(); });
        tile(x + 24, y, 110, 22, name + " " + value + "%", 0, false, () -> {});
        tile(x + 136, y, 22, 22, "+", 0, false, () -> { set.accept(Math.min(max, value + 10)); changed(); });
    }

    private void tile(int x, int y, int w, int h, String label, int swatch, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, swatch, selected));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lPvP-Settings", cx, top + 9, 0xFFFFFFFF);
        preview(g, cx - 160, top + 30, 320, 82);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            if (t.swatch != 0) Theme.box(g, t.x + 4, t.y + 4, t.w - 8, t.h - 8, t.swatch);
            g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
        }
    }

    // so sieht es im Spiel ungefaehr aus
    private void preview(GuiGraphics g, int x, int y, int w, int h) {
        int bottom = y + h;
        g.enableScissor(x, y, x + w, bottom);
        Art.scene(g, x, y, w, h, 4, 100, 100, 100);
        int fireTop = bottom - (8 + PvpSettings.fireHeight * 56 / 100);
        Art.flame(g, x + 4, fireTop, 4);
        Art.flame(g, x + w - 68, fireTop, 4);
        float shieldY = bottom - 24 + (100 - PvpSettings.shieldHeight) * 0.36F;
        float totemY = bottom - 24 + (100 - PvpSettings.totemHeight) * 0.36F;
        Art.item(g, new ItemStack(Items.SHIELD), x + 90, shieldY, 3.0F);
        Art.item(g, new ItemStack(Items.TOTEM_OF_UNDYING), x + w - 90, totemY, 3.0F);
        float pulse = 1.0F + 0.06F * (float) Math.sin(System.currentTimeMillis() / 200.0);
        Art.item(g, new ItemStack(Items.TOTEM_OF_UNDYING), x + w / 2.0F, y + h / 2.0F,
            PvpSettings.popScale() * 3.0F * pulse);
        g.fill(x + w / 2 - 4, y + h / 2, x + w / 2 + 5, y + h / 2 + 1, 0xCCFFFFFF); // Fadenkreuz
        g.fill(x + w / 2, y + h / 2 - 4, x + w / 2 + 1, y + h / 2 + 5, 0xCCFFFFFF);
        g.disableScissor();
        Theme.outline(g, x, y, w, h, 0xAAFFFFFF);
    }
}
