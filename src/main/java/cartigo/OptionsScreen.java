package cartigo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Einfaches Menue: grosse Knoepfe in zwei Spalten, ein Klick schaltet weiter
public class OptionsScreen extends Screen {
    public record Row(Supplier<String> label, Runnable click, Supplier<int[][]> preview) {}

    private final Screen parent;
    private final List<Row> rows;
    private final Supplier<String> info;

    public OptionsScreen(Screen parent, String title, Supplier<String> info, List<Row> rows) {
        super(Component.literal(title));
        this.parent = parent;
        this.info = info;
        this.rows = new ArrayList<>(rows);
        this.rows.add(new Row(() -> "Zurück", this::onClose, null));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private int x(int i) {
        return width / 2 - 164 + (i % 2) * 166;
    }

    private int y(int i) {
        return height / 2 - 70 + (i / 2) * 34;
    }

    @Override
    protected void init() {
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            addWidget(Button.builder(Component.literal(row.label().get()), b -> row.click().run())
                .bounds(x(i), y(i), 162, 30).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§l" + title.getString(), cx, top + 9, 0xFFFFFFFF);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int x = x(i);
            int y = y(i);
            boolean hover = mouseX >= x && mouseX < x + 162 && mouseY >= y && mouseY < y + 30;
            Theme.card(g, x, y, 162, 30, hover, false);
            int[][] px = row.preview() == null ? null : row.preview().get();
            if (px != null) {
                for (int py = 0; py < 16; py++) {
                    for (int qx = 0; qx < 16; qx++) {
                        if ((px[py][qx] >>> 24) > 20) g.fill(x + 6 + qx, y + 7 + py, x + 7 + qx, y + 8 + py, px[py][qx]);
                    }
                }
            }
            g.drawCenteredString(font, row.label().get(), x + 81 + (px == null ? 0 : 10), y + 11, 0xFFFFFFFF);
        }
        g.drawCenteredString(font, info.get(), cx, top + 218, 0xFFBFE8FF);
    }
}
