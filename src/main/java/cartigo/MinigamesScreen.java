package cartigo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MinigamesScreen extends Screen {
    private final Screen parent;

    public MinigamesScreen(Screen parent) {
        super(Component.literal("Minigames"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        addRenderableWidget(Button.builder(Component.literal("§lSchach"), b -> minecraft.setScreen(new ChessScreen(this)))
            .bounds(cx - 154, cy - 30, 150, 60).build());
        addRenderableWidget(Button.builder(Component.literal("§lFlappy Bee"), b -> minecraft.setScreen(new FlappyScreen(this)))
            .bounds(cx + 4, cy - 30, 150, 60).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
            .bounds(cx - 50, cy + 84, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.window(g, width / 2 - 170, height / 2 - 100, 340, 214);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "§lMinigames", width / 2, height / 2 - 91, 0xFFFFFFFF);
    }
}
