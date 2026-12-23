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
            }).bounds(cx - 100, top + 42 + i * 22, 200, 20).build();
            rows.add(b);
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.literal("▲"), b -> { scroll = Math.max(0, scroll - ROWS); refresh(); })
            .bounds(cx + 104, top + 42, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
            if (scroll + ROWS < found.size()) scroll += ROWS;
            refresh();
        }).bounds(cx + 104, top + 130, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 90;
        g.drawCenteredString(font, "§lDrop Guard: Item anklicken zum Sichern", cx, top + 4, 0xFFFFFFFF);
        for (int i = 0; i < rows.size() && scroll + i < found.size(); i++) {
            ItemStack stack = found.get(scroll + i);
            g.renderItem(stack, cx - 122, top + 44 + i * 22);
            if (DropGuard.isLocked(stack)) DropGuard.drawLock(g, cx - 112, top + 42 + i * 22, 1);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
