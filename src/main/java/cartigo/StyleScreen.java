package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.packs.repository.PackRepository;

public class StyleScreen extends Screen {
    private static final String[] STYLES = {"Lila-Original", "Cartigos-Blitze", "Nyki0r", "TikTok", "Wellen", "Sterne"};
    private static final String[] COLORS = {"Lila", "Tuerkis", "Rot", "Gruen", "Pink", "Gold", "Weiss"};
    private static final int[] RGB = {0xFF9B4DE0, 0xFF2FD6CF, 0xFFD93636, 0xFF3FD14A, 0xFFE84FB0, 0xFFE8B425, 0xFFE8E8E8};
    private static final String FOLDER = "cartigo_styles_active";

    private static int style = 0;
    private static final List<Integer> colors = new ArrayList<>(List.of(0)); // bis zu 3 Farben
    private static boolean totemOn = false;
    private static boolean hat = true;
    private static int eyes = -1; // -1 = normal
    private static final String[] CRYSTALS = {
        "aus", "lila_weiss", "lila_voll", "tuerkis_weiss", "tuerkis_voll", "rot_weiss",
        "rot_voll", "gruen_weiss", "gruen_voll", "pink_weiss", "pink_voll", "gold_weiss",
        "gold_voll", "orange_weiss", "orange_voll", "schwarz_weiss", "schwarz_voll", "illuminati"};
    private static int crystal = 0;
    private static int scaleLevel = 1;
    private static boolean counterOn = true;
    private static int glintMode = 0; // 0 = Mod, 1 = Normal, 2 = gar keiner, 3 = eigener
    private static String customGlint = "";

    public static boolean counterOn() {
        load();
        return counterOn;
    }

    static void toggleCounter() {
        counterOn = !counterOn;
        saveQuietly();
    }
    private static final String[] SKIES = {"aus", "christmas", "sternennacht", "sonnenuntergang", "galaxie", "polarlicht"};
    private static final String[] SKY_NAMES = {"Aus", "Christmas", "Sterne", "Abendrot", "Galaxie", "Polarlicht"};
    private static int skyChoice = 0;
    private final int[][][] skyPreviews = new int[SKIES.length][][];
    private float shownScale = 1.0F;
    private static boolean filterOn = false;
    private static int saturation = 130; // Prozent
    private static int contrast = 110;
    private static int brightness = 105;
    private static final float[] SCALES = {1.0F, 1.5F, 2.0F, 2.75F, 3.5F};
    public static final Identifier FILTER = Identifier.fromNamespaceAndPath("cartigo_styles", "color");

    public static float itemScale() {
        return SCALES[scaleLevel - 1];
    }

    public static boolean filterOn() {
        return filterOn;
    }

    private static void saveQuietly() {
        try {
            save();
        } catch (IOException e) {
            status = "Fehler: " + e.getMessage();
        }
    }

    // ein Regler: Name, Wert, Minus und Plus
    private void slider(int y, String name, int value, java.util.function.IntConsumer set) {
        int cx = width / 2;
        tile(cx - 154, y, 40, 22, "-", -1, 0, false, () -> { set.accept(Math.max(50, value - 10)); filterOn = true; open(6); });
        tile(cx - 110, y, 220, 22, name + ": " + value + "%", -1, 0, false, () -> {});
        tile(cx + 114, y, 40, 22, "+", -1, 0, false, () -> { set.accept(Math.min(200, value + 10)); filterOn = true; open(6); });
    }
    private final int[][][] crystalPreviews = new int[CRYSTALS.length][][];
    private static boolean loaded = false;
    private static String status = "";

    private final Screen parent;
    private int page = 0; // 0 = Start, 1 = Glints, 2 = Farben, 3 = Totem
    private final List<Tile> tiles = new ArrayList<>();
    private final int[][][] previews = new int[STYLES.length][][];
    private int[][] totemPreview;

    private record Tile(int x, int y, int w, int h, String label, int styleIcon, int swatch, boolean selected) {}

    public StyleScreen(Screen parent) {
        super(Component.literal("Cartigo Styles"));
        this.parent = parent;
        load();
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
        buildPreviews();
        if (page == 0) {
            // oben gross: das Wichtigste
            tile(cx - 164, cy - 70, 106, 52, "§lPvP-Settings", -10, 0, false,
                () -> minecraft.setScreen(new PvpScreen(this)));
            tile(cx - 53, cy - 70, 106, 52, "§lTotem-Counter", -11, 0, counterOn,
                () -> minecraft.setScreen(new CounterScreen(this)));
            tile(cx + 58, cy - 70, 106, 52, "§lAuktion", -12, 0, Auction.state == Auction.State.RUNNING,
                () -> minecraft.setScreen(new AuctionScreen(this)));
            // darunter klein: Neues und Aussehen
            small(0, "Kill-FX", -20, () -> minecraft.setScreen(ExtraMenus.kills(this)));
            small(1, "Cosmetics", -21, () -> minecraft.setScreen(ExtraMenus.cosmetics(this)));
            small(2, "Keyboard", -22, () -> minecraft.setScreen(ExtraMenus.keys(this)));
            small(3, "Items", -23, () -> minecraft.setScreen(ExtraMenus.items(this)));
            small(4, "Glints", -13, () -> open(1));
            small(5, "Farben", -14, () -> open(2));
            small(6, "Totem", -15, () -> open(3));
            small(7, "Crystals", -16, () -> open(4));
            small(8, "Himmel", -17, () -> open(7));
            small(9, "Drop Guard", -4, () -> minecraft.setScreen(new DropGuardScreen(this)));
            small(10, "Scale: " + scaleLevel, -18, () -> open(5));
            small(11, "Bild", -19, () -> open(6));
            tile(cx - 164, cy + 84, 79, 20, "Anwenden", -1, 0, false, this::apply);
            tile(cx - 81, cy + 84, 79, 20, "Ausschalten", -1, 0, false, this::disable);
            tile(cx + 2, cy + 84, 79, 20, "§lMinigames", -1, 0, false,
                () -> minecraft.setScreen(new MinigamesScreen(this)));
            tile(cx + 85, cy + 84, 79, 20, "Fertig", -1, 0, false, this::onClose);
        } else if (page == 5) {
            String which = ItemScale.count() == 0 ? "Alle Items" : ItemScale.count() + " ausgewählt";
            tile(cx - 100, cy - 28, 200, 20, "Items wählen: " + which, -1, 0, false,
                () -> minecraft.setScreen(new ItemScaleScreen(this)));
            status = "1 = normal, 5 = ganz groß (nur Items am Boden)";
            for (int i = 1; i <= 5; i++) {
                int n = i;
                tile(cx - 154 + (i - 1) * 63, cy - 66, 56, 34, String.valueOf(i), -100 - i, 0, i == scaleLevel,
                    () -> { scaleLevel = n; saveQuietly(); open(5); });
            }
            tile(cx - 50, cy + 84, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else if (page == 7) {
            status = "Danach Anwenden. Braucht eine Himmel-Mod.";
            for (int i = 0; i < SKIES.length; i++) {
                int n = i;
                tile(cx - 154 + (i % 3) * 104, cy - 60 + (i / 3) * 64, 100, 60, SKY_NAMES[i],
                    i == 0 ? -1 : 200 + i, 0, i == skyChoice, () -> { skyChoice = n; saveQuietly(); open(7); });
            }
            tile(cx - 104, cy + 82, 100, 20, "Anwenden", -1, 0, false, () -> { apply(); open(0); });
            tile(cx + 4, cy + 82, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else if (page == 6) {
            status = "Danach auf Anwenden klicken";
            slider(cy - 6, "Sättigung", saturation, v -> saturation = v);
            slider(cy + 18, "Kontrast", contrast, v -> contrast = v);
            slider(cy + 42, "Helligkeit", brightness, v -> brightness = v);
            tile(cx - 154, cy + 66, 100, 18, "Wie im Video", -1, 0, false,
                () -> { saturation = 150; contrast = 120; brightness = 110; filterOn = true; open(6); });
            tile(cx - 50, cy + 66, 100, 18, "Normal", -1, 0, false,
                () -> { saturation = 100; contrast = 100; brightness = 100; open(6); });
            tile(cx + 54, cy + 66, 100, 18, "Filter: " + (filterOn ? "An" : "Aus"), -1, 0, filterOn,
                () -> { filterOn = !filterOn; open(6); });
            tile(cx - 104, cy + 88, 100, 20, "Anwenden", -1, 0, false, () -> { apply(); open(0); });
            tile(cx + 4, cy + 88, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else if (page == 4) {
            for (int i = 0; i < CRYSTALS.length; i++) {
                int n = i;
                String[] part = CRYSTALS[i].split("_");
                String label = part.length == 2 ? part[0] : CRYSTALS[i].equals("aus") ? "Aus" : "Illumi";
                if (part.length == 2 && part[1].equals("voll")) label = label + " V";
                tile(cx - 167 + (i % 6) * 56, cy - 66 + (i / 6) * 49, 54, 47, label,
                    i == 0 ? -1 : 100 + i, 0, i == crystal, () -> { crystal = n; apply(); open(4); });
            }
            tile(cx - 50, cy + 84, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else if (page == 1) {
            for (int i = 0; i < STYLES.length; i++) {
                int n = i;
                tile(cx - 154 + (i % 3) * 104, cy - 58 + (i / 3) * 66, 100, 62, STYLES[i], i, 0, glintMode == 0 && i == style, () -> {
                    style = n;
                    glintMode = 0;
                    if (STYLES[n].equals("TikTok")) { // Pink wie im Video
                        colors.clear();
                        colors.add(4);
                    }
                    apply();
                    open(0);
                });
            }
            String[] modes = {"Mod-Glint", "Normal", "Keiner"};
            for (int i = 0; i < modes.length; i++) {
                int n = i;
                tile(cx - 164 + i * 66, cy + 82, 63, 20, modes[i], -1, 0, i == glintMode,
                    () -> { glintMode = n; apply(); open(1); });
            }
            tile(cx + 34, cy + 82, 63, 20, "§lEigene", -1, 0, glintMode == 3,
                () -> minecraft.setScreen(new GlintImportScreen(this)));
            tile(cx + 100, cy + 82, 63, 20, "Zurück", -1, 0, false, () -> open(0));
        } else if (page == 2) {
            for (int i = 0; i < COLORS.length; i++) {
                int n = i;
                tile(cx - 154 + (i % 4) * 78, cy - 58 + (i / 4) * 60, 74, 56, COLORS[i], -1, RGB[i],
                    colors.contains(i), () -> {
                        if (colors.contains(n)) {
                            if (colors.size() > 1) colors.remove(Integer.valueOf(n));
                        } else {
                            if (colors.size() == 3) colors.remove(0);
                            colors.add(n);
                        }
                        open(2);
                    });
            }
            status = "1 bis 3 Farben anklicken, dann Anwenden";
            tile(cx - 104, cy + 82, 100, 20, "Anwenden", -1, 0, false, () -> { apply(); open(0); });
            tile(cx + 4, cy + 82, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        } else {
            tile(cx - 154, cy - 58, 100, 70, "Vorschau", -2, 0, false, () -> {});
            tile(cx - 50, cy - 58, 204, 33, "Eigenes Totem: " + (totemOn ? "An" : "Aus"), -1, 0, totemOn,
                () -> { totemOn = !totemOn; open(3); });
            tile(cx - 50, cy - 21, 204, 33, "Weihnachtsmütze: " + (hat ? "An" : "Aus"), -1, 0, hat,
                () -> { hat = !hat; totemOn = true; open(3); });
            for (int i = -1; i < COLORS.length; i++) {
                int n = i;
                int k = i + 1;
                tile(cx - 154 + (k % 4) * 78, cy + 18 + (k / 4) * 30, 74, 26, i < 0 ? "Normal" : COLORS[i], -1, 0,
                    eyes == i, () -> { eyes = n; totemOn = true; open(3); });
            }
            status = "Farbe = Augenfarbe";
            tile(cx - 104, cy + 82, 100, 20, "Anwenden", -1, 0, false, () -> { apply(); open(0); });
            tile(cx + 4, cy + 82, 100, 20, "Zurück", -1, 0, false, () -> open(0));
        }
    }

    private static ItemStack icon(int code) {
        return new ItemStack(switch (code) {
            case -10 -> Items.SHIELD;
            case -11 -> Items.TOTEM_OF_UNDYING;
            case -12 -> Items.GOLD_INGOT;
            case -13 -> Items.ENCHANTED_BOOK;
            case -14 -> Items.PURPLE_DYE;
            case -15 -> Items.TOTEM_OF_UNDYING;
            case -16 -> Items.END_CRYSTAL;
            case -17 -> Items.ENDER_EYE;
            case -18 -> Items.DIAMOND_SWORD;
            case -20 -> Items.TRIDENT;
            case -21 -> Items.FEATHER;
            case -22 -> Items.COMPARATOR;
            case -23 -> Items.GOLDEN_APPLE;
            default -> Items.PAINTING;
        });
    }

    private void small(int i, String label, int icon, Runnable run) {
        tile(width / 2 - 167 + (i % 4) * 84, height / 2 - 14 + (i / 4) * 32, 82, 29, label, icon, 0, false, run);
    }

    // Unsichtbar darunter liegt ein normaler Button, darueber wird die Box gemalt
    private void tile(int x, int y, int w, int h, String label, int icon, int swatch, boolean selected, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label, icon, swatch, selected));
    }

    private void open(int next) {
        if (next == 0 && !status.startsWith("Angewendet") && !status.startsWith("Fehler")) status = "";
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
        Theme.window(g, left, top, 340, 214);
        g.drawCenteredString(font, "§lCartigo Styles", cx, top + 9, 0xFFFFFFFF);

        ItemStack sample = page == 5 ? ItemScale.preview() : ItemStack.EMPTY;
        for (Tile t : tiles) {
            boolean hover = mouseX >= t.x && mouseX < t.x + t.w && mouseY >= t.y && mouseY < t.y + t.h;
            Theme.card(g, t.x, t.y, t.w, t.h, hover, t.selected);
            boolean smallCard = page == 0 && t.h == 29;
            if (t.styleIcon <= -100) {
                Art.item(g, sample, t.x + t.w / 2.0F, t.y + 12, 0.45F + (-100 - t.styleIcon) * 0.13F);
            } else if (t.styleIcon <= -10) {
                Art.item(g, icon(t.styleIcon), smallCard ? t.x + 12 : t.x + t.w / 2.0F, t.y + (smallCard ? 15 : 22), smallCard ? 1.0F : 2.0F);
            } else if (smallCard && t.styleIcon == -4) {
                DropGuard.drawLock(g, t.x + 7, t.y + 8, 2);
            } else if (t.styleIcon >= 200) {
                paint(g, skyPreviews[t.styleIcon - 200], t.x + (t.w - 48) / 2, t.y + 6, 2);
            } else if (t.styleIcon >= 100) {
                paint(g, crystalPreviews[t.styleIcon - 100], t.x + (t.w - 32) / 2, t.y + 2, 2);
            } else if (t.styleIcon >= 0) {
                int size = t.h >= 60 ? 2 : 1;
                paint(g, previews[t.styleIcon], t.x + (t.w - 24 * size) / 2, t.y + 6, size);
            } else if (t.styleIcon == -2) {
                int size = t.h >= 60 ? 3 : 2;
                paint(g, totemPreview, t.x + (t.w - 16 * size) / 2, t.y + 6, size);
            } else if (t.styleIcon == -4) {
                DropGuard.drawLock(g, t.x + t.w / 2 - 10, t.y + 10, 4);
            } else if (t.swatch != 0) {
                int size = Math.min(32, t.h - 22);
                Theme.box(g, t.x + (t.w - size) / 2, t.y + 6, size, size, t.swatch);
                int number = colorNumber(t.swatch);
                if (number > 0 && page == 2) {
                    Theme.box(g, t.x + t.w - 17, t.y + 3, 14, 13, 0xFFFFD35C);
                    g.drawCenteredString(font, String.valueOf(number), t.x + t.w - 10, t.y + 6, 0xFF000000);
                }
            }
            int textY = t.styleIcon != -1 || t.swatch != 0 ? t.y + t.h - 13 : t.y + (t.h - 8) / 2;
            if (smallCard) {
                g.drawCenteredString(font, t.label, t.x + 22 + (t.w - 22) / 2, t.y + 11, 0xFFFFFFFF);
            } else {
                g.drawCenteredString(font, t.label, t.x + t.w / 2, textY, 0xFFFFFFFF);
            }
        }
        if (page == 6) {
            Art.scene(g, cx - 154, cy - 72, 150, 63, 3, 100, 100, 100);
            Art.scene(g, cx + 4, cy - 72, 150, 63, 3, saturation, contrast, brightness);
            g.drawString(font, "§lVorher", cx - 150, cy - 68, 0xFFFFFFFF);
            g.drawString(font, "§lNachher", cx + 8, cy - 68, 0xFFFFFFFF);
        }
        if (page == 5) {
            Art.scene(g, cx - 154, cy - 6, 308, 87, 3, 100, 100, 100);
            // Schwert liegt auf dem Boden, wippt und waechst weich zur gewaehlten Stufe
            shownScale += (itemScale() - shownScale) * 0.12F;
            int ground = cy + 72;
            float bob = (float) Math.sin(System.currentTimeMillis() / 300.0) * 3.0F;
            int shadow = (int) (7 * shownScale);
            Theme.box(g, cx - shadow, ground - 3, shadow * 2, 4, 0x88000000);
            g.pose().pushMatrix();
            g.pose().translate(cx, ground - 6 + bob);
            g.pose().scale(shownScale, shownScale);
            g.renderItem(sample, -8, -16);
            g.pose().popMatrix();
        }
        g.drawCenteredString(font, status, cx, top + 216, 0xFF55FF55);
    }

    private static int colorNumber(int rgb) {
        for (int i = 0; i < colors.size(); i++) {
            if (RGB[colors.get(i)] == rgb) return i + 1;
        }
        return 0;
    }

    private void writeGlint(Path misc) throws IOException {
        String[] targets = {"enchanted_glint_armor.png", "enchanted_glint_item.png"};
        for (String target : targets) {
            Files.deleteIfExists(misc.resolve(target));
            Files.deleteIfExists(misc.resolve(target + ".mcmeta"));
        }
        if (glintMode == 1) return; // Normal: nichts ersetzen
        if (glintMode == 3) {       // eigener Glint, Farben bleiben wie im Original
            Files.copy(GlintImportScreen.folder().resolve(customGlint + ".armor.png"), misc.resolve(targets[0]));
            Files.copy(GlintImportScreen.folder().resolve(customGlint + ".item.png"), misc.resolve(targets[1]));
            for (String target : targets) {
                Files.writeString(misc.resolve(target + ".mcmeta"), "{\"texture\":{\"blur\":true}}",
                    StandardCharsets.UTF_8);
            }
            return;
        }
        if (glintMode == 2) {       // schwarz wird beim Glint unsichtbar
            try (NativeImage black = new NativeImage(64, 64, false)) {
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) black.setPixel(x, y, 0xFF000000);
                }
                for (String target : targets) black.writeToFile(misc.resolve(target));
            }
            return;
        }
        try (NativeImage pattern = read(patternPath(style))) {
            int w = pattern.getWidth();
            int h = pattern.getHeight();
            try (NativeImage out = new NativeImage(w, h, false)) {
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        out.setPixel(x, y, colorAt(pattern, x, y, style));
                    }
                }
                // Ruestung UND Items
                for (String target : new String[] {"enchanted_glint_armor.png", "enchanted_glint_item.png"}) {
                    out.writeToFile(misc.resolve(target));
                    Files.writeString(misc.resolve(target + ".mcmeta"), "{\"texture\":{\"blur\":true}}",
                        StandardCharsets.UTF_8);
                }
            }
        }
    }

    boolean usesCustom(String name) {
        return glintMode == 3 && customGlint.equals(name);
    }

    void useCustom(String name) {
        glintMode = 3;
        customGlint = name;
        apply();
    }

    void apply() {
        try {
            Path root = minecraft.getResourcePackDirectory().resolve(FOLDER);
            Path misc = root.resolve("assets/minecraft/textures/misc");
            Path item = root.resolve("assets/minecraft/textures/item");
            Files.createDirectories(misc);
            Files.createDirectories(item);
            Files.writeString(root.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Cartigo Styles\",\"min_format\":75,\"max_format\":75}}",
                StandardCharsets.UTF_8);
            writeGlint(misc);
            Path totem = item.resolve("totem_of_undying.png");
            Files.deleteIfExists(totem);
            if (totemOn) {
                int[][] px = totemPixels();
                try (NativeImage out = new NativeImage(16, 16, true)) {
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            out.setPixel(x, y, px[y][x]);
                        }
                    }
                    out.writeToFile(totem);
                }
            }
            Path entity = root.resolve("assets/minecraft/textures/entity/end_crystal/end_crystal.png");
            Path crystalItem = item.resolve("end_crystal.png");
            Files.deleteIfExists(entity);
            Files.deleteIfExists(crystalItem);
            if (crystal > 0) {
                Files.createDirectories(entity.getParent());
                try (NativeImage a = read("/crystals/" + CRYSTALS[crystal] + ".png");
                     NativeImage b = read("/crystals/" + CRYSTALS[crystal] + "_item.png")) {
                    a.writeToFile(entity);
                    b.writeToFile(crystalItem);
                }
            }
            Path skyDir = root.resolve("assets/minecraft/optifine/sky/world0");
            Files.deleteIfExists(skyDir.resolve("sky1.properties"));
            Files.deleteIfExists(skyDir.resolve("sky1.png"));
            if (skyChoice > 0) {
                Files.createDirectories(skyDir);
                try (InputStream in = StyleScreen.class.getResourceAsStream("/skies/" + SKIES[skyChoice] + ".png")) {
                    if (in == null) throw new IOException("Himmel fehlt");
                    Files.copy(in, skyDir.resolve("sky1.png"));
                }
                Files.writeString(skyDir.resolve("sky1.properties"),
                    "source=./sky1.png\nblend=replace\nrotate=true\naxis=0.0 -0.2 0.0\n", StandardCharsets.UTF_8);
            }
            Path effects = root.resolve("assets/cartigo_styles/post_effect");
            Files.createDirectories(effects);
            Files.writeString(effects.resolve("color.json"), filterJson(), StandardCharsets.UTF_8);
            minecraft.gameRenderer.clearPostEffect();
            PvpSettings.writeFire(root);
            ItemLooks.write(root);
            save();

            PackRepository repo = minecraft.getResourcePackRepository();
            repo.reload();
            repo.removePack("file/" + FOLDER);
            boolean added = repo.addPack("file/" + FOLDER);
            minecraft.options.updateResourcePacks(repo);
            minecraft.reloadResourcePacks();
            status = added ? "Angewendet: " + (glintMode == 0 ? STYLES[style] : glintMode == 1 ? "normaler Glint" : glintMode == 2 ? "kein Glint" : customGlint)
                : "Fehler: Pack wurde nicht gefunden";
        } catch (IOException e) {
            status = "Fehler: " + e.getMessage();
        }
    }

    private static String filterJson() {
        String pass = "{\"vertex_shader\":\"minecraft:core/screenquad\",\"fragment_shader\":\"%s\","
            + "\"inputs\":[{\"sampler_name\":\"In\",\"target\":\"%s\"}],\"output\":\"%s\",\"uniforms\":{%s}}";
        String values = "\"CartigoConfig\":[" + number("Saturation", saturation) + "," + number("Contrast", contrast)
            + "," + number("Brightness", brightness) + "]";
        String blit = "\"BlitConfig\":[{\"name\":\"ColorModulate\",\"type\":\"vec4\",\"value\":[1.0,1.0,1.0,1.0]}]";
        return "{\"targets\":{\"swap\":{}},\"passes\":["
            + String.format(Locale.ROOT, pass, "cartigo_styles:post/color", "minecraft:main", "swap", values) + ","
            + String.format(Locale.ROOT, pass, "minecraft:post/blit", "swap", "minecraft:main", blit) + "]}";
    }

    private static String number(String name, int percent) {
        return "{\"name\":\"" + name + "\",\"type\":\"float\",\"value\":" + (percent / 100.0) + "}";
    }

    private void disable() {
        filterOn = false;
        minecraft.gameRenderer.clearPostEffect();
        saveQuietly();
        PackRepository repo = minecraft.getResourcePackRepository();
        repo.removePack("file/" + FOLDER);
        minecraft.options.updateResourcePacks(repo);
        status = "Ausgeschaltet";
    }

    private static NativeImage read(String path) throws IOException {
        try (InputStream in = StyleScreen.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Datei fehlt: " + path);
            }
            return NativeImage.read(in);
        }
    }

    // Muster (grau) einfaerben: Farben laufen wellig ineinander, helle Stellen werden weisslich
    private static String patternPath(int i) {
        String name = STYLES[i].equals("TikTok") ? "nyki0r" : STYLES[i].toLowerCase(Locale.ROOT);
        return "/patterns/" + name + ".png";
    }

    private static int colorAt(NativeImage pattern, int x, int y, int look) {
        double u = 2 * Math.PI * x / pattern.getWidth();
        double v = 2 * Math.PI * y / pattern.getHeight();
        double t = (Math.sin(u + v + 1.3 * Math.sin(2 * u - 2 * v)) + 1) / 2;
        double pos = t * (colors.size() - 1);
        int a = (int) Math.min(pos, Math.max(0, colors.size() - 2));
        int c1 = RGB[colors.get(a)];
        int c2 = RGB[colors.get(Math.min(a + 1, colors.size() - 1))];
        double f = Math.max(0, Math.min(1, pos - a));
        double light = (pattern.getPixel(x, y) & 255) / 255.0;
        double white = Math.max(0, light - 0.75) * 2.8;
        double band = 0;
        if (STYLES[look].equals("TikTok")) {
            double d = ((double) x / pattern.getWidth() + (double) y / pattern.getHeight()) % 1.0 - 0.5;
            band = Math.exp(-(d / 0.1) * (d / 0.1));
        }
        int result = 0xFF000000;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double c = ((c1 >> shift) & 255) * (1 - f) + ((c2 >> shift) & 255) * f;
            c = c * (0.25 + 0.75 * light);
            c = c + (255 - c) * white;
            c = c * (1 + 1.5 * band) + 45 * band;
            result |= ((int) Math.min(255, c)) << shift;
        }
        return result;
    }

    private static int[][] totemPixels() throws IOException {
        int[][] px = new int[16][16];
        try (NativeImage base = read("/totem/base.png"); NativeImage cap = read("/totem/hat.png")) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int p = base.getPixel(x, y);
                    int g = (p >> 8) & 255;
                    boolean isEye = (p >>> 24) != 0 && (p & 255) > g + 20;
                    if (isEye && eyes >= 0) {
                        double keep = g > 150 ? 1.0 : 0.6;
                        int c = RGB[eyes];
                        p = 0xFF000000 | ((int) (((c >> 16) & 255) * keep) << 16)
                            | ((int) (((c >> 8) & 255) * keep) << 8) | (int) ((c & 255) * keep);
                    }
                    if (hat && (cap.getPixel(x, y) >>> 24) != 0) {
                        p = cap.getPixel(x, y);
                    }
                    px[y][x] = p;
                }
            }
        }
        return px;
    }

    private void buildPreviews() {
        try {
            for (int i = 0; i < STYLES.length; i++) {
                previews[i] = new int[24][24];
                try (NativeImage pattern = read(patternPath(i))) {
                    for (int y = 0; y < 24; y++) {
                        for (int x = 0; x < 24; x++) {
                            previews[i][y][x] = colorAt(pattern, x * pattern.getWidth() / 24, y * pattern.getHeight() / 24, i);
                        }
                    }
                }
            }
            totemPreview = totemPixels();
            for (int i = 1; i < SKIES.length; i++) {
                try (NativeImage img = read("/skies/" + SKIES[i] + ".png")) {
                    // unteres linkes Feld = eine Seitenansicht
                    int face = img.getWidth() / 3;
                    skyPreviews[i] = new int[16][24];
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 24; x++) {
                            skyPreviews[i][y][x] = img.getPixel(x * face / 24, face + y * face / 16);
                        }
                    }
                }
            }
            for (int i = 1; i < CRYSTALS.length; i++) {
                try (NativeImage img = read("/crystals/" + CRYSTALS[i] + "_item.png")) {
                    crystalPreviews[i] = new int[16][16];
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            crystalPreviews[i][y][x] = img.getPixel(x, y);
                        }
                    }
                }
            }
        } catch (IOException e) {
            status = "Fehler: " + e.getMessage();
        }
    }

    private static void paint(GuiGraphics g, int[][] px, int x0, int y0, int size) {
        if (px == null) return;
        for (int y = 0; y < px.length; y++) {
            for (int x = 0; x < px[y].length; x++) {
                if ((px[y][x] >>> 24) != 0) {
                    g.fill(x0 + x * size, y0 + y * size, x0 + (x + 1) * size, y0 + (y + 1) * size, px[y][x]);
                }
            }
        }
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_styles.properties");
    }

    private static void save() throws IOException {
        Properties p = new Properties();
        p.setProperty("glintMode", String.valueOf(glintMode));
        p.setProperty("customGlint", customGlint);
        p.setProperty("style", String.valueOf(style));
        p.setProperty("colors", String.join(",", colors.stream().map(Object::toString).toList()));
        p.setProperty("totemOn", String.valueOf(totemOn));
        p.setProperty("hat", String.valueOf(hat));
        p.setProperty("eyes", String.valueOf(eyes));
        p.setProperty("crystal", String.valueOf(crystal));
        p.setProperty("scale", String.valueOf(scaleLevel));
        p.setProperty("counter", String.valueOf(counterOn));
        p.setProperty("sky", String.valueOf(skyChoice));
        p.setProperty("filterOn", String.valueOf(filterOn));
        p.setProperty("saturation", String.valueOf(saturation));
        p.setProperty("contrast", String.valueOf(contrast));
        p.setProperty("brightness", String.valueOf(brightness));
        try (var out = Files.newOutputStream(configFile())) {
            p.store(out, "Cartigo Styles");
        }
    }

    static void load() {
        if (loaded || !Files.exists(configFile())) return;
        loaded = true;
        try (var in = Files.newInputStream(configFile())) {
            Properties p = new Properties();
            p.load(in);
            glintMode = Math.floorMod(Integer.parseInt(p.getProperty("glintMode", "0")), 4);
            customGlint = p.getProperty("customGlint", "");
            style = Math.floorMod(Integer.parseInt(p.getProperty("style", "0")), STYLES.length);
            colors.clear();
            for (String c : p.getProperty("colors", "0").split(",")) {
                colors.add(Math.floorMod(Integer.parseInt(c), COLORS.length));
            }
            totemOn = Boolean.parseBoolean(p.getProperty("totemOn", "false"));
            hat = Boolean.parseBoolean(p.getProperty("hat", "true"));
            eyes = Integer.parseInt(p.getProperty("eyes", "-1"));
            crystal = Math.floorMod(Integer.parseInt(p.getProperty("crystal", "0")), CRYSTALS.length);
            scaleLevel = Math.max(1, Math.min(5, Integer.parseInt(p.getProperty("scale", "1"))));
            skyChoice = Math.floorMod(Integer.parseInt(p.getProperty("sky", "0")), SKIES.length);
            counterOn = Boolean.parseBoolean(p.getProperty("counter", "true"));
            filterOn = Boolean.parseBoolean(p.getProperty("filterOn", "false"));
            saturation = Integer.parseInt(p.getProperty("saturation", "130"));
            contrast = Integer.parseInt(p.getProperty("contrast", "110"));
            brightness = Integer.parseInt(p.getProperty("brightness", "105"));
        } catch (IOException | NumberFormatException e) {
            status = "Einstellungen konnten nicht geladen werden";
        }
    }
}
