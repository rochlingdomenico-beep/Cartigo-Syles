package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

public class StyleScreen extends Screen {
    private static final String[] STYLES = {"Lila-Original", "Cartigos-Blitze", "Nyki0r", "TikTok", "Wellen", "Sterne"};
    private static final String[] COLORS = {"Lila", "Tuerkis", "Rot", "Gruen", "Pink", "Gold", "Weiss"};
    private static final int[] RGB = {0xFF9B4DE0, 0xFF2FD6CF, 0xFFD93636, 0xFF3FD14A, 0xFFE84FB0, 0xFFE8B425, 0xFFE8E8E8};
    private static final Identifier PREVIEWS =
        Identifier.fromNamespaceAndPath("cartigo_styles", "textures/gui/previews.png");
    private static final String FOLDER = "cartigo_styles_active";

    private static int style = 0;
    private static int color = 0;
    private static String status = "";

    private int page = 0; // 0 = Start, 1 = Glints, 2 = Farben
    private final List<Tile> tiles = new ArrayList<>();

    private record Tile(int x, int y, int w, int h, String label, int styleIcon, int swatch, boolean selected) {}

    public StyleScreen() {
        super(Component.literal("Cartigo Styles"));
    }

    @Override
    protected void init() {
        tiles.clear();
        int cx = width / 2;
        int cy = height / 2;
        if (page == 0) {
            tile(cx - 124, cy - 50, 120, 70, "Armor Glints", style, 0, false, () -> open(1));
            tile(cx + 4, cy - 50, 120, 70, "Farben", -1, RGB[color], false, () -> open(2));
            tile(cx - 124, cy + 28, 120, 26, "Anwenden", -1, 0, false, this::apply);
            tile(cx + 4, cy + 28, 120, 26, "Ausschalten", -1, 0, false, this::disable);
            tile(cx - 50, cy + 62, 100, 20, "Fertig", -1, 0, false, this::onClose);
        } else if (page == 1) {
            for (int i = 0; i < STYLES.length; i++) {
                int n = i;
                tile(cx - 154 + (i % 3) * 104, cy - 58 + (i / 3) * 66, 100, 62, STYLES[i], i, 0,
                    i == style, () -> { style = n; apply(); open(0); });
            }
            tile(cx - 50, cy + 82, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else {
            for (int i = 0; i < COLORS.length; i++) {
                int n = i;
                tile(cx - 154 + (i % 4) * 78, cy - 50 + (i / 4) * 60, 74, 56, COLORS[i], -1, RGB[i],
                    i == color, () -> { color = n; apply(); open(0); });
            }
            tile(cx - 50, cy + 82, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        }
    }

    // Unsichtbar darunter liegt ein normaler Button, darueber wird die Box gemalt
    private void tile(int x, int y, int w, int h, String label, int icon, int swatch, boolean selected, Runnable run) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, icon, swatch, selected));
    }

    private void open(int next) {
        page = next;
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        int left = cx - 170;
        int top = cy - 100;

        // Fenster: dunkles Tannengruen mit rotem Rahmen und Schneekante
        g.fill(left - 3, top - 3, left + 343, top + 213, 0xFFB3202A);
        g.fill(left, top, left + 340, top + 210, 0xFF10301F);
        g.fill(left, top, left + 340, top + 28, 0xFFB3202A);
        for (int x = 0; x < 340; x += 10) {
            g.fill(left + x, top + 28, left + x + 10, top + 31 + (x * 7 % 11) / 2, 0xFFFFFFFF);
        }
        // Lichterkette
        long time = System.currentTimeMillis();
        for (int i = 0; i < 17; i++) {
            int c = RGB[(int) ((i + time / 400) % RGB.length)];
            g.fill(left + 8 + i * 20, top + 3, left + 12 + i * 20, top + 7, c);
        }
        g.drawCenteredString(font, "§l✦ Cartigo Styles ✦", cx, top + 12, 0xFFFFFFFF);

        // Schnee
        for (int i = 0; i < 45; i++) {
            int x = left + (i * 79) % 336;
            int y = top + 34 + (int) ((time / (30 + i % 5 * 9) + i * 53) % 172);
            g.fill(x, y, x + 2, y + 2, 0x99FFFFFF);
        }

        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            int border = t.selected ? 0xFFFFD700 : hover ? 0xFFFFFFFF : 0xFFC8A24A;
            g.fill(t.x, t.y, t.x + t.w, t.y + t.h, border);
            g.fill(t.x + 2, t.y + 2, t.x + t.w - 2, t.y + t.h - 2, hover ? 0xFF8C1C24 : 0xFF1C4A30);
            if (t.styleIcon >= 0) {
                int size = Math.min(48, t.h - 22);
                g.blit(RenderPipelines.GUI_TEXTURED, PREVIEWS, t.x + (t.w - size) / 2, t.y + 6,
                    t.styleIcon * size, color * size, size, size, STYLES.length * size, COLORS.length * size);
            } else if (t.swatch != 0) {
                int size = Math.min(40, t.h - 22);
                g.fill(t.x + (t.w - size) / 2, t.y + 6, t.x + (t.w + size) / 2, t.y + 6 + size, t.swatch);
            }
            int textY = t.styleIcon >= 0 || t.swatch != 0 ? t.y + t.h - 13 : t.y + (t.h - 8) / 2;
            g.drawCenteredString(font, t.label, t.x + t.w / 2, textY, 0xFFFFFFFF);
        }
        g.drawCenteredString(font, status, cx, top + 216, 0xFF55FF55);
    }

    private void apply() {
        try {
            Path root = minecraft.getResourcePackDirectory().resolve(FOLDER);
            Path misc = root.resolve("assets/minecraft/textures/misc");
            Files.createDirectories(misc);
            Files.writeString(root.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Cartigo Styles\",\"min_format\":75,\"max_format\":75}}",
                StandardCharsets.UTF_8);
            String name = (STYLES[style] + "_" + COLORS[color]).toLowerCase(Locale.ROOT);
            // Ruestung UND Items, sonst sieht man an Waffen keine Aenderung
            for (String target : new String[] {"enchanted_glint_armor.png", "enchanted_glint_item.png"}) {
                copy(name + ".png", misc.resolve(target));
                Files.writeString(misc.resolve(target + ".mcmeta"), "{\"texture\":{\"blur\":true}}",
                    StandardCharsets.UTF_8);
            }

            PackRepository repo = minecraft.getResourcePackRepository();
            repo.reload();
            repo.removePack("file/" + FOLDER);
            boolean added = repo.addPack("file/" + FOLDER);
            minecraft.options.updateResourcePacks(repo);
            minecraft.reloadResourcePacks();
            status = added ? "Angewendet: " + STYLES[style] + " " + COLORS[color]
                : "Fehler: Pack wurde nicht gefunden";
        } catch (IOException e) {
            status = "Fehler: " + e.getMessage();
        }
    }

    private void disable() {
        PackRepository repo = minecraft.getResourcePackRepository();
        repo.removePack("file/" + FOLDER);
        minecraft.options.updateResourcePacks(repo);
        status = "Ausgeschaltet";
    }

    private static void copy(String file, Path target) throws IOException {
        try (InputStream in = StyleScreen.class.getResourceAsStream("/glints/" + file)) {
            if (in == null) {
                throw new IOException("Glint fehlt: " + file);
            }
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
