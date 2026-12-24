package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GlintImportScreen extends Screen {
    private static final int PER_PAGE = 8;
    private final StyleScreen parent;
    private final List<Tile> tiles = new ArrayList<>();
    private final Map<String, int[]> previews = new HashMap<>();
    private String status = "";
    private int page = 0;

    private record Tile(int x, int y, int w, int h, String label, String glint, boolean selected) {}

    public GlintImportScreen(StyleScreen parent) {
        super(Component.literal("Eigene Glints"));
        this.parent = parent;
    }

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_glints");
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // Dateien ins Fenster ziehen
    @Override
    public void onFilesDrop(List<Path> files) {
        add(files);
    }

    private void add(List<Path> files) {
        int added = 0;
        for (Path file : files) {
            try {
                if (GlintFiles.importFile(file, folder()) != null) added++;
            } catch (IOException | IllegalArgumentException e) {
                // kaputtes Paket ueberspringen
            }
        }
        status = added == 0 ? "Kein Glint gefunden" : added + " Glint(s) hinzugefügt";
        previews.clear();
        rebuildWidgets();
    }

    private void searchPacks() {
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> packs = Files.newDirectoryStream(minecraft.getResourcePackDirectory(), "*.zip")) {
            packs.forEach(files::add);
        } catch (IOException e) {
            status = "Ordner nicht lesbar";
            return;
        }
        add(files);
    }

    @Override
    protected void init() {
        tiles.clear();
        int cx = width / 2;
        int top = height / 2 - 100;
        List<String> names = GlintFiles.list(folder());
        int pages = Math.max(1, (names.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * PER_PAGE; i < Math.min(names.size(), (page + 1) * PER_PAGE); i++) {
            String name = names.get(i);
            int k = i - page * PER_PAGE;
            int x = cx - 164 + (k % 2) * 166;
            int y = top + 46 + (k / 2) * 32;
            tile(x, y, 140, 30, name, name, parent.usesCustom(name), () -> {
                parent.useCustom(name);
                status = "Ausgewählt: " + name;
                rebuildWidgets();
            });
            tile(x + 142, y + 5, 20, 20, "X", null, false, () -> {
                try {
                    GlintFiles.delete(folder(), name);
                } catch (IOException e) {
                    status = "Löschen ging nicht";
                }
                rebuildWidgets();
            });
        }
        tile(cx - 164, top + 188, 130, 20, "Packs durchsuchen", null, false, this::searchPacks);
        tile(cx - 30, top + 188, 22, 20, "<", null, false, () -> { page--; rebuildWidgets(); });
        tile(cx - 6, top + 188, 22, 20, ">", null, false, () -> { page++; rebuildWidgets(); });
        tile(cx + 64, top + 188, 100, 20, "Zurück", null, false, this::onClose);
    }

    private void tile(int x, int y, int w, int h, String label, String glint, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, glint, selected));
    }

    // 12x12 Punkte aus dem Glint-Bild
    private int[] preview(String name) {
        return previews.computeIfAbsent(name, n -> {
            int[] out = new int[144];
            try (InputStream in = Files.newInputStream(folder().resolve(n + ".item.png"));
                 NativeImage img = NativeImage.read(in)) {
                for (int y = 0; y < 12; y++) {
                    for (int x = 0; x < 12; x++) {
                        out[y * 12 + x] = 0xFF000000 | img.getPixel(x * img.getWidth() / 12, y * img.getHeight() / 12);
                    }
                }
            } catch (IOException e) {
                // bleibt leer
            }
            return out;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        g.drawCenteredString(font, "§lEigene Glints", cx, top + 9, 0xFFFFFFFF);
        g.drawCenteredString(font, "Zieh ein Texturenpaket (.zip) oder Glint-Bild (.png) hier rein", cx, top + 32, 0xFFFFD35C);
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            if (t.glint != null) {
                int[] px = preview(t.glint);
                for (int i = 0; i < 144; i++) {
                    int x = t.x + 3 + (i % 12) * 2;
                    int y = t.y + 3 + (i / 12) * 2;
                    g.fill(x, y, x + 2, y + 2, px[i]);
                }
                g.drawString(font, font.plainSubstrByWidth(t.label, t.w - 36), t.x + 32, t.y + 11, 0xFFFFFFFF);
            } else {
                g.drawCenteredString(font, t.label, t.x + t.w / 2, t.y + (t.h - 8) / 2, 0xFFFFFFFF);
            }
        }
        g.drawCenteredString(font, status, cx, top + 216, 0xFF55FF55);
    }
}
