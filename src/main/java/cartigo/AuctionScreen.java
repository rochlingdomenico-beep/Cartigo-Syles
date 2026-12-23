package cartigo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class AuctionScreen extends Screen {
    private static final int[] MINUTES = {1, 2, 5, 10, 30};
    private static final int[] EXTRA = {0, 15, 30, 60};
    private final Screen parent;
    private final List<Tile> tiles = new ArrayList<>();
    private EditBox minBox;
    private String minText = AuctionParser.format(Auction.minBid);
    private String status = "";
    private int shown = -1;

    private record Tile(int x, int y, int w, int h, String label, boolean selected) {}

    public AuctionScreen(Screen parent) {
        super(Component.literal("Auktion"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void tick() {
        if (shown != Auction.version) rebuildWidgets();
    }

    @Override
    protected void init() {
        tiles.clear();
        minBox = null;
        shown = Auction.version;
        int cx = width / 2;
        int top = height / 2 - 100;
        if (Auction.state == Auction.State.IDLE) {
            EditBox box = new EditBox(font, cx - 10, top + 78, 150, 18, Component.literal("Mindestgebot"));
            box.setValue(minText);
            box.setResponder(t -> minText = t);
            addWidget(box);
            minBox = box;
            for (int i = 0; i < MINUTES.length; i++) {
                int n = MINUTES[i];
                tile(cx - 60 + i * 42, top + 102, 40, 20, n + " m", n == Auction.minutes,
                    () -> { Auction.minutes = n; rebuildWidgets(); });
            }
            for (int i = 0; i < EXTRA.length; i++) {
                int n = EXTRA[i];
                tile(cx - 60 + i * 52, top + 126, 50, 20, n == 0 ? "Aus" : "+" + n + "s", n == Auction.extraSeconds,
                    () -> { Auction.extraSeconds = n; rebuildWidgets(); });
            }
            tile(cx - 100, top + 150, 200, 18, "Ansagen im Chat: " + (Auction.announce ? "An" : "Aus"), Auction.announce,
                () -> { Auction.announce = !Auction.announce; rebuildWidgets(); });
            tile(cx - 100, top + 170, 200, 18, "§lAuktion starten", true, this::startAuction);
        } else {
            List<String> names = Auction.bidders();
            boolean running = Auction.state == Auction.State.RUNNING;
            for (int i = 0; i < Math.min(5, names.size()); i++) {
                String name = names.get(i);
                int y = top + 82 + i * 20;
                if (running) {
                    tile(cx + 108, y, 50, 18, "Löschen", false, () -> { Auction.remove(name); rebuildWidgets(); });
                } else if (!name.equals(Auction.leader())) {
                    tile(cx + 62, y, 96, 18, "/pay kopieren", false, () -> {
                        minecraft.keyboardHandler.setClipboard("/pay " + name + " " + (long) Auction.bid(name));
                        status = "Kopiert! Im Chat mit Strg+V einfügen";
                    });
                }
            }
            if (running) {
                tile(cx - 154, top + 190, 100, 20, "Abbrechen", false, () -> { Auction.cancel(); rebuildWidgets(); });
                tile(cx - 50, top + 190, 100, 20, "Jetzt beenden", false, () -> { Auction.finish(); rebuildWidgets(); });
            } else {
                tile(cx - 154, top + 190, 204, 20, "Neue Auktion (alles zurückgezahlt?)", false, () -> {
                    Auction.state = Auction.State.IDLE;
                    Auction.version++;
                    status = "";
                    rebuildWidgets();
                });
            }
        }
        tile(cx + 54, top + 190, 100, 20, "Zurück", false, this::onClose);
    }

    private void startAuction() {
        double min = AuctionParser.amount(minText);
        if (minecraft.player == null) {
            status = "Geh zuerst auf einen Server";
        } else if (minecraft.player.getMainHandItem().isEmpty()) {
            status = "Nimm zuerst ein Item in die Hand";
        } else if (min < 0) {
            status = "Mindestgebot z. B. 1M oder 500k";
        } else {
            Auction.minBid = min;
            status = "";
            Auction.start(minecraft.player.getMainHandItem());
            rebuildWidgets();
        }
    }

    private void tile(int x, int y, int w, int h, String label, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, selected));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lAuktion", cx, top + 9, 0xFFFFFFFF);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
        }
        ItemStack stack = Auction.state != Auction.State.IDLE ? Auction.item
            : minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        Theme.box(g, cx - 154, top + 32, 44, 44, 0x88000000);
        if (!stack.isEmpty()) Art.item(g, stack, cx - 132, top + 54, 2.5F);
        String name = stack.isEmpty() ? "Kein Item in der Hand"
            : (stack.getCount() > 1 ? stack.getCount() + "x " : "") + stack.getHoverName().getString();
        g.drawString(font, "§l" + name, cx - 102, top + 36, 0xFFFFFFFF);
        if (Auction.state == Auction.State.IDLE) {
            g.drawString(font, "Das Item aus deiner Hand", cx - 102, top + 50, 0xFFCCCCCC);
            g.drawString(font, "Mindestgebot:", cx - 154, top + 83, 0xFFFFFFFF);
            g.drawString(font, "Dauer:", cx - 154, top + 108, 0xFFFFFFFF);
            g.drawString(font, "Extra-Zeit:", cx - 154, top + 132, 0xFFFFFFFF);
            if (minBox != null) minBox.render(g, mouseX, mouseY, delta);
        } else {
            String leader = Auction.leader();
            if (Auction.state == Auction.State.RUNNING) {
                long s = Auction.secondsLeft();
                g.drawString(font, "§lNoch " + s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60,
                    cx - 102, top + 50, s <= 30 ? 0xFFFF5555 : 0xFF55FF55);
            } else {
                g.drawString(font, "§lVorbei!", cx - 102, top + 50, 0xFFFFD35C);
            }
            g.drawString(font, leader == null ? "Noch kein gültiges Gebot"
                : (Auction.state == Auction.State.RUNNING ? "Vorne: " : "Gewinner: ") + leader + " ("
                    + AuctionParser.format(Auction.bid(leader)) + ")", cx - 102, top + 64, 0xFFFFD35C);
            List<String> names = Auction.bidders();
            for (int i = 0; i < Math.min(5, names.size()); i++) {
                String n = names.get(i);
                g.drawString(font, (i + 1) + ". " + n + ": " + AuctionParser.format(Auction.bid(n)),
                    cx - 154, top + 87 + i * 20, n.equals(leader) ? 0xFF55FF55 : 0xFFFFFFFF);
            }
            if (!Auction.unknown.isEmpty()) {
                g.drawCenteredString(font, font.plainSubstrByWidth("Nicht erkannt: " + Auction.unknown, 320),
                    cx, top + 226, 0xFFFF8888);
            }
        }
        g.drawCenteredString(font, status, cx, top + 216, 0xFF55FF55);
    }
}
