package cartigo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class DropGuardScreen extends Screen {
    private static final int ROWS = 5;
    private final Screen parent;
    private String search = "";
    private int scroll = 0;
    private final List<ItemStack> found = new ArrayList<>();
    private final List<Button> rows = new ArrayList<>();

    public DropGuardScreen(Screen parent) {
        super(Component.literal("Drop Guard"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rows.clear();
        int cx = width / 2;
        int top = height / 2 - 90;
        EditBox box = new EditBox(font, cx - 100, top + 18, 200, 18, Component.literal("Suche"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            scroll = 0;
            refresh();
        });
        addRenderableWidget(box);
        setInitialFocus(box);
        for (int i = 0; i < ROWS; i++) {
            int n = i;
            Button b = Button.builder(Component.empty(), button -> {
                if (scroll + n < found.size()) {
                    DropGuard.toggle(DropGuard.id(found.get(scroll + n)));
                    refresh();
                }
            }).bounds(cx - 126, top + 42 + i * 22, 226, 20).build();
            rows.add(b);
            addWidget(b);
        }
        addWidget(Button.builder(Component.literal("▲"), b -> { scroll = Math.max(0, scroll - ROWS); refresh(); })
            .bounds(cx + 104, top + 42, 20, 20).build());
        addWidget(Button.builder(Component.literal("▼"), b -> {
            if (scroll + ROWS < found.size()) scroll += ROWS;
            refresh();
        }).bounds(cx + 104, top + 130, 20, 20).build());
        addWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
            .bounds(cx - 50, top + 160, 100, 20).build());
        refresh();
    }

    private void refresh() {
        found.clear();
        String query = search.toLowerCase(Locale.ROOT).trim();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            String id = DropGuard.id(stack);
            boolean match = query.isEmpty() || id.contains(query)
                || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
            if (match) {
                // gesicherte Items stehen oben
                if (DropGuard.isLocked(id)) found.add(0, stack);
                else found.add(stack);
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            Button b = rows.get(i);
            b.visible = scroll + i < found.size();
            if (b.visible) {
                ItemStack stack = found.get(scroll + i);
                String mark = DropGuard.isLocked(stack) ? "§c[Gesichert] " : "";
                b.setMessage(Component.literal(mark + stack.getHoverName().getString()));
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        Theme.window(g, width / 2 - 150, height / 2 - 98, 300, 196);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 90;
        g.drawCenteredString(font, "§lDrop Guard", cx, top + 1, 0xFFFFFFFF);
        for (int i = 0; i < rows.size() && scroll + i < found.size(); i++) {
            ItemStack stack = found.get(scroll + i);
            int y = top + 42 + i * 22;
            boolean hover = mouseX >= cx - 126 && mouseX < cx + 100 && mouseY >= y && mouseY < y + 20;
            boolean locked = DropGuard.isLocked(stack);
            Theme.card(g, cx - 126, y, 226, 20, hover, locked);
            g.renderItem(stack, cx - 122, y + 2);
            g.drawString(font, stack.getHoverName(), cx - 100, y + 6, 0xFFFFFFFF);
            if (locked) DropGuard.drawLock(g, cx + 86, y + 4, 2);
        }
        button(g, mouseX, mouseY, cx + 104, top + 42, 20, 20, "▲");
        button(g, mouseX, mouseY, cx + 104, top + 130, 20, 20, "▼");
        button(g, mouseX, mouseY, cx - 50, top + 160, 100, 20, "Zurück");
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label) {
        Theme.card(g, x, y, w, h, mx >= x && mx < x + w && my >= y && my < y + h, false);
        g.drawCenteredString(font, label, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
