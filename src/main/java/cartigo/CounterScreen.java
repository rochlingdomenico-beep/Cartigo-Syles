package cartigo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CounterScreen extends Screen {
    private final StyleScreen parent;
    private final List<Tile> tiles = new ArrayList<>();
    private String info = "";

    private record Tile(int x, int y, int w, int h, String label, boolean selected) {}

    public CounterScreen(StyleScreen parent) {
        super(Component.literal("Totem-Counter"));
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
        tile(cx - 100, cy - 68, 200, 22, "Anzeige: " + (StyleScreen.counterOn() ? "An" : "Aus"),
            StyleScreen.counterOn(), () -> { StyleScreen.toggleCounter(); rebuildWidgets(); });
        for (int i = 0; i < TotemCounter.SIZES.length; i++) {
            int n = i;
            tile(cx - 154 + i * 104, cy - 36, 100, 22, TotemCounter.SIZES[i], i == TotemCounter.size,
                () -> { TotemCounter.size = n; TotemCounter.save(); rebuildWidgets(); });
        }
        for (int i = 0; i < TotemCounter.MODES.length; i++) {
            int n = i;
            tile(cx - 154 + i * 104, cy - 4, 100, 22, TotemCounter.MODES[i], i == TotemCounter.mode,
                () -> { TotemCounter.mode = n; TotemCounter.save(); rebuildWidgets(); });
        }
        tile(cx - 100, cy + 32, 200, 26, "Reset: ab jetzt neu zählen", false,
            () -> { TotemCounter.resetAll(); info = "Zurückgesetzt!"; });
        tile(cx - 50, cy + 84, 100, 20, "Zurück", false, this::onClose);
    }

    private void tile(int x, int y, int w, int h, String label, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, selected));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        int top = cy - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lTotem-Counter", cx, top + 9, 0xFFFFFFFF);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
        }
        g.drawCenteredString(font, "So sieht es aus: Gegner" + TotemCounter.label(5), cx, cy + 66, 0xFFFFFFFF);
        g.drawCenteredString(font, info, cx, top + 216, 0xFF55FF55);
    }
}
