package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;

public class StyleScreen extends Screen {
    private static final String[] STYLES = {"Lila-Original", "Cartigos-Blitze", "Nyki0r", "Wellen", "Sterne"};
    private static final String[] COLORS = {"Lila", "Tuerkis", "Rot", "Gruen", "Pink", "Gold", "Weiss"};
    private static final String FOLDER = "cartigo_styles_active";
    private static int style = 0;
    private static int color = 0;
    private String status = "";

    public StyleScreen() {
        super(Component.literal("Cartigo Styles"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 50;
        addRenderableWidget(Button.builder(Component.literal("Glint: " + STYLES[style]), b -> {
            style = (style + 1) % STYLES.length;
            b.setMessage(Component.literal("Glint: " + STYLES[style]));
        }).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Farbe: " + COLORS[color]), b -> {
            color = (color + 1) % COLORS.length;
            b.setMessage(Component.literal("Farbe: " + COLORS[color]));
        }).bounds(x, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Anwenden"), b -> apply())
            .bounds(x, y + 56, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Ausschalten"), b -> disable())
            .bounds(x, y + 80, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
            .bounds(x, y + 104, 200, 20).build());
    }

    private void apply() {
        try {
            Path root = minecraft.getResourcePackDirectory().resolve(FOLDER);
            Path misc = root.resolve("assets/minecraft/textures/misc");
            Files.createDirectories(misc);
            Files.writeString(root.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Cartigo Styles\",\"min_format\":75,\"max_format\":75}}",
                StandardCharsets.UTF_8);
            String name = (STYLES[style] + "_" + COLORS[color]).toLowerCase(java.util.Locale.ROOT);
            copy(name + ".png", misc.resolve("enchanted_glint_armor.png"));
            Path meta = misc.resolve("enchanted_glint_armor.png.mcmeta");
            Files.deleteIfExists(meta);
            copy(name + ".mcmeta", meta);

            PackRepository repo = minecraft.getResourcePackRepository();
            repo.reload();
            repo.removePack("file/" + FOLDER);
            repo.addPack("file/" + FOLDER); // ganz oben einsortieren
            minecraft.options.updateResourcePacks(repo);
            minecraft.reloadResourcePacks(); // auch wenn sich nur die Datei geaendert hat
            status = "Angewendet!";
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
            if (in != null) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 75, 0xFFFFFFFF);
        graphics.drawCenteredString(font, status, width / 2, height / 2 + 82, 0xFF55FF55);
    }
}
