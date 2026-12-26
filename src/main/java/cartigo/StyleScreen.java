package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

    private static boolean loaded = false;
    private static String status = "";

    private static final String[] PACK_DIR = {"", "faithful", "pp"};
    private static final String[] PACK_NAMES = {"", "Faithful 32x", "Pixel Perfection"};
    private static final String[] TABS = {"Texturen", "Glint", "Cosmetics", "Kill-Effekte", "Anzeige", "PvP", "Extras"};
    private static final String[] ON_OFF = {"Aus", "An"};
    private static final String[] GLINT_MODES = {"Mod-Glint", "Normal", "Keiner", "Eigener"};
    private static final int ROW = 36;
    private static int tab = 0;

    private final Screen parent;
    private int scroll = 0;
    private final List<Entry> entries = new ArrayList<>();
    private final Map<String, int[][]> thumbs = new HashMap<>();
    private int[][] totemPreview;
    private final int[][][] previews = new int[STYLES.length][][];

    // eine Zeile im rechten Bereich
    private static final class Entry {
        String label = "";
        Supplier<String> value;
        IntConsumer step;      // -1 = zurueck, +1 = weiter
        Runnable open;         // Knopf statt Pfeile
        String openLabel = "Öffnen";
        Supplier<int[][]> preview;
        boolean swatches;
        boolean header;
    }

    public StyleScreen(Screen parent) {
        super(Component.literal("Cartigo Styles"));
        this.parent = parent;
        load();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private int winW() {
        return Math.min(420, width - 12);
    }

    private int winH() {
        return Math.min(300, height - 6);
    }

    private int left() {
        return (width - winW()) / 2;
    }

    private int top() {
        return (height - winH()) / 2;
    }

    private int visibleRows() {
        return Math.max(1, (winH() - 74) / ROW);
    }

    private Entry add(String label) {
        Entry e = new Entry();
        e.label = label;
        entries.add(e);
        return e;
    }

    private void header(String text) {
        add(text).header = true;
    }

    private Entry choice(String label, Supplier<String> value, IntConsumer step) {
        Entry e = add(label);
        e.value = value;
        e.step = step;
        return e;
    }

    private void action(String label, String button, Runnable run) {
        Entry e = add(label);
        e.open = run;
        e.openLabel = button;
    }

    private Entry extra(String label, String key, String[] values) {
        return choice(label, () -> values[Extra.get(key, values.length)],
            d -> Extra.set(key, Math.floorMod(Extra.get(key, values.length) + d, values.length)));
    }

    // Aenderung an Texturen: merken und auf Anwenden hinweisen
    private void changed() {
        saveQuietly();
        status = "Jetzt auf Anwenden klicken";
    }

    private int totemChoice() {
        int pack = Extra.get("totemPack", 3);
        return pack > 0 ? pack + 1 : totemOn ? 1 : 0;
    }

    private void setTotem(int choice) {
        totemOn = choice == 1;
        Extra.set("totemPack", choice >= 2 ? choice - 1 : 0);
        changed();
    }

    private String crystalName(int i) {
        if (i >= CRYSTALS.length) return PACK_NAMES[i - CRYSTALS.length + 1];
        String name = CRYSTALS[i].replace('_', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private int crystalChoice() {
        int pack = Extra.get("crystalPack", 3);
        return pack > 0 ? CRYSTALS.length + pack - 1 : crystal;
    }

    private void setCrystal(int choice) {
        if (choice >= CRYSTALS.length) {
            Extra.set("crystalPack", choice - CRYSTALS.length + 1);
        } else {
            Extra.set("crystalPack", 0);
            crystal = choice;
        }
        changed();
    }

    private int[][] crystalThumb() {
        int i = crystalChoice();
        if (i == 0) return thumb("vanilla-crystal", "/assets/minecraft/textures/item/end_crystal.png");
        if (i >= CRYSTALS.length) {
            return thumb("pack-crystal" + i, "/public/" + PACK_DIR[i - CRYSTALS.length + 1] + "/item/end_crystal.png");
        }
        return thumb("crystal" + i, "/crystals/" + CRYSTALS[i] + "_item.png");
    }

    private int[][] totemThumb() {
        int i = totemChoice();
        if (i == 1) {
            if (totemPreview == null) {
                try {
                    totemPreview = totemPixels();
                } catch (IOException e) {
                    totemPreview = new int[16][16];
                }
            }
            return totemPreview;
        }
        if (i == 0) return thumb("vanilla-totem", "/assets/minecraft/textures/item/totem_of_undying.png");
        return thumb("pack-totem" + i, "/public/" + PACK_DIR[i - 1] + "/item/totem_of_undying.png");
    }

    private int[][] thumb(String key, String path) {
        return thumbs.computeIfAbsent(key, k -> ItemLooks.thumb(path.startsWith("/assets/")
            ? net.minecraft.client.Minecraft.class.getResourceAsStream(path)
            : StyleScreen.class.getResourceAsStream(path)));
    }

    private void buildEntries() {
        entries.clear();
        if (tab == 0) {
            header("Items und Blöcke");
            choice("Totem", () -> new String[] {"Normal", "Cartigo", "Faithful 32x", "Pixel Perfection"}[totemChoice()],
                d -> setTotem(Math.floorMod(totemChoice() + d, 4))).preview = this::totemThumb;
            choice("Totem-Augen", () -> eyes < 0 ? "Normal" : COLORS[eyes], d -> {
                eyes = Math.floorMod(eyes + 1 + d, COLORS.length + 1) - 1;
                totemPreview = null;
                setTotem(1);
            });
            choice("Totem-Mütze", () -> hat ? "An" : "Aus", d -> {
                hat = !hat;
                totemPreview = null;
                setTotem(1);
            });
            int crystals = CRYSTALS.length + 2;
            choice("Crystal", () -> crystalName(crystalChoice()),
                d -> setCrystal(Math.floorMod(crystalChoice() + d, crystals))).preview = this::crystalThumb;
            for (int i = 0; i < ItemLooks.ITEMS.length; i++) {
                int n = i;
                int count = ItemLooks.STYLES.length;
                choice(ItemLooks.ITEMS[n], () -> ItemLooks.STYLES[Extra.get(ItemLooks.KEYS[n], count)], d -> {
                    Extra.set(ItemLooks.KEYS[n], Math.floorMod(Extra.get(ItemLooks.KEYS[n], count) + d, count));
                    changed();
                }).preview = () -> ItemLooks.preview(n);
            }
            header("Faithful: faithfulpack.net");
            header("Pixel Perfection: XSSheep, CC BY-SA 4.0");
        } else if (tab == 1) {
            header("Glint auf Rüstung und Items");
            choice("Art", () -> GLINT_MODES[glintMode], d -> {
                glintMode = Math.floorMod(glintMode + d, customGlint.isEmpty() ? 3 : 4);
                changed();
            });
            choice("Muster", () -> STYLES[style], d -> {
                style = Math.floorMod(style + d, STYLES.length);
                glintMode = 0;
                changed();
            }).preview = () -> small(previews[style]);
            add("Farben").swatches = true;
            header("Bis zu 3 Farben gleichzeitig anklicken");
            action("Eigene Glints", "Öffnen", () -> minecraft.setScreen(new GlintImportScreen(this)));
        } else if (tab == 2) {
            header("Sichtbar in der Ansicht von außen (F5)");
            extra("Kopf", "cosHead", Cosmetics.HEAD);
            extra("Rücken", "cosBack", Cosmetics.BACK);
            extra("Schulter", "cosPet", Cosmetics.PET);
            extra("Aura", "cosAura", Cosmetics.AURA);
            extra("Farbe", "cosColor", Cosmetics.COLORS);
            extra("Mit Freunden teilen", "share", ON_OFF);
            header("Teilen sendet UUID + Auswahl an ntfy.sh");
            action("Anschauen", "F5-Ansicht", () -> {
                minecraft.setScreen(null);
                minecraft.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            });
        } else if (tab == 3) {
            header("Wenn du jemanden killst");
            extra("Effekt", "killFx", KillEffects.NAMES);
            extra("Auch bei Mobs", "killMobs", ON_OFF);
            action("Ausprobieren", "Testen", () -> {
                minecraft.setScreen(null);
                KillEffects.test();
            });
        } else if (tab == 4) {
            header("Tasten-Anzeige");
            extra("Anzeigen", "keys", ON_OFF);
            extra("Ort", "keysPos", Keystrokes.POS);
            extra("Größe", "keysSize", Keystrokes.SIZE);
            extra("Farbe", "keysColor", Keystrokes.COLOR);
            header("Bildfarben (danach Anwenden)");
            choice("Farbfilter", () -> filterOn ? "An" : "Aus", d -> {
                filterOn = !filterOn;
                changed();
            });
            choice("Sättigung", () -> saturation + "%", d -> {
                saturation = Math.max(50, Math.min(200, saturation + d * 10));
                filterOn = true;
                changed();
            });
            choice("Kontrast", () -> contrast + "%", d -> {
                contrast = Math.max(50, Math.min(200, contrast + d * 10));
                filterOn = true;
                changed();
            });
            choice("Helligkeit", () -> brightness + "%", d -> {
                brightness = Math.max(50, Math.min(200, brightness + d * 10));
                filterOn = true;
                changed();
            });
            header("Himmel (braucht Nuit + Nuit Interop)");
            choice("Himmel", () -> SKY_NAMES[skyChoice], d -> {
                skyChoice = Math.floorMod(skyChoice + d, SKIES.length);
                changed();
            });
            header("Items am Boden");
            choice("Größe", () -> String.valueOf(scaleLevel), d -> {
                scaleLevel = Math.max(1, Math.min(5, scaleLevel + d));
                saveQuietly();
            });
            action("Welche Items", "Wählen", () -> minecraft.setScreen(new ItemScaleScreen(this)));
        } else if (tab == 5) {
            action("Feuer, Schild, Totem, Partikel", "Öffnen", () -> minecraft.setScreen(new PvpScreen(this)));
            action("Totem-Counter", "Öffnen", () -> minecraft.setScreen(new CounterScreen(this)));
            action("Drop Guard", "Öffnen", () -> minecraft.setScreen(new DropGuardScreen(this)));
            action("Auktion", "Öffnen", () -> minecraft.setScreen(new AuctionScreen(this)));
        } else {
            action("Schach und Flappy Bee", "Spielen", () -> minecraft.setScreen(new MinigamesScreen(this)));
            action("Alle Texturen ausschalten", "Aus", this::disable);
        }
    }

    private static int[][] small(int[][] big) {
        if (big == null) return null;
        int[][] px = new int[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) px[y][x] = big[y * big.length / 16][x * big.length / 16];
        }
        return px;
    }

    private record Tile(int x, int y, int w, int h, String label) {}

    private final List<Tile> tiles = new ArrayList<>();

    private void button(int x, int y, int w, int h, String label, Runnable run) {
        addWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build());
        tiles.add(new Tile(x, y, w, h, label));
    }

    @Override
    protected void init() {
        tiles.clear();
        buildPreviews();
        buildEntries();
        scroll = Math.max(0, Math.min(scroll, entries.size() - visibleRows()));
        int l = left();
        int t = top();
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addWidget(Button.builder(Component.literal(TABS[i]), b -> {
                tab = n;
                scroll = 0;
                rebuildWidgets();
            }).bounds(l + 6, t + 46 + i * 22, 92, 20).build());
        }
        int x = l + 104;
        int w = winW() - 122;
        for (int i = 0; i < visibleRows() && scroll + i < entries.size(); i++) {
            Entry e = entries.get(scroll + i);
            int y = t + 46 + i * ROW;
            if (e.header) continue;
            if (e.open != null) {
                button(x + w - 80, y + 8, 76, 18, e.openLabel, e.open);
            } else if (e.step != null) {
                button(x + w - 130, y + 8, 16, 18, "<", () -> { e.step.accept(-1); rebuildWidgets(); });
                button(x + w - 20, y + 8, 16, 18, ">", () -> { e.step.accept(1); rebuildWidgets(); });
            } else if (e.swatches) {
                for (int c = 0; c < COLORS.length; c++) {
                    int n = c;
                    addWidget(Button.builder(Component.literal(COLORS[c]), b -> {
                        toggleColor(n);
                        rebuildWidgets();
                    }).bounds(x + w - 4 - (COLORS.length - c) * 22, y + 8, 18, 18).build());
                }
            }
        }
        if (entries.size() > visibleRows()) {
            button(l + winW() - 15, t + 46, 11, 18, "▲", () -> scrollBy(-1));
            button(l + winW() - 15, t + 46 + visibleRows() * ROW - 20, 11, 18, "▼", () -> scrollBy(1));
        }
        int by = t + winH() - 25;
        button(x, by, 90, 18, "§lAnwenden", () -> { apply(); rebuildWidgets(); });
        button(l + winW() - 93, by, 72, 18, "Fertig", this::onClose);
        button(l + winW() - 22, t + 8, 18, 18, "✕", this::onClose);
    }

    private void toggleColor(int n) {
        if (colors.contains(n)) {
            if (colors.size() > 1) colors.remove(Integer.valueOf(n));
        } else {
            if (colors.size() == 3) colors.remove(0);
            colors.add(n);
        }
        glintMode = 0;
        changed();
    }

    private void scrollBy(int rows) {
        scroll = Math.max(0, Math.min(scroll + rows, entries.size() - visibleRows()));
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amountX, double amountY) {
        if (amountY != 0) scrollBy(amountY > 0 ? -1 : 1);
        return true;
    }

    // Durchsichtig: die Welt bleibt scharf zu sehen, nur leicht abgedunkelt
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) {
            super.renderBackground(g, mouseX, mouseY, delta);
        } else {
            g.fill(0, 0, width, height, 0x30000010);
        }
    }

    private void big(GuiGraphics g, String text, int x, int y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, text, 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    private static Item tabIcon(int i) {
        return switch (i) {
            case 0 -> Items.TOTEM_OF_UNDYING;
            case 1 -> Items.ENCHANTED_BOOK;
            case 2 -> Items.GOLDEN_HELMET;
            case 3 -> Items.NETHERITE_SWORD;
            case 4 -> Items.COMPASS;
            case 5 -> Items.END_CRYSTAL;
            default -> Items.CAKE;
        };
    }

    // Symbol fuer Zeilen ohne eigenes Vorschaubild
    private static Item rowIcon(String label) {
        return switch (label) {
            case "Art" -> Items.ENCHANTED_BOOK;
            case "Farben" -> Items.BRUSH;
            case "Eigene Glints" -> Items.PAINTING;
            case "Kopf" -> Items.GOLDEN_HELMET;
            case "Rücken" -> Items.ELYTRA;
            case "Schulter" -> Items.BONE;
            case "Aura" -> Items.NETHER_STAR;
            case "Farbe" -> Items.PINK_DYE;
            case "Mit Freunden teilen" -> Items.PLAYER_HEAD;
            case "Anschauen" -> Items.SPYGLASS;
            case "Effekt" -> Items.FIREWORK_ROCKET;
            case "Auch bei Mobs" -> Items.ZOMBIE_HEAD;
            case "Ausprobieren" -> Items.LIGHTNING_ROD;
            case "Anzeigen", "Ort", "Größe" -> Items.COMPASS;
            case "Farbfilter", "Sättigung", "Kontrast", "Helligkeit" -> Items.GLOWSTONE_DUST;
            case "Himmel" -> Items.ELYTRA;
            case "Welche Items" -> Items.CHEST;
            case "Feuer, Schild, Totem, Partikel" -> Items.SHIELD;
            case "Totem-Counter" -> Items.TOTEM_OF_UNDYING;
            case "Drop Guard" -> Items.TRIPWIRE_HOOK;
            case "Auktion" -> Items.GOLD_INGOT;
            case "Schach und Flappy Bee" -> Items.HONEYCOMB;
            default -> Items.BARRIER;
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int l = left();
        int t = top();
        Theme.snow(g, 0, 0, width, height, 50, 0x66FFFFFF);
        big(g, "§lCartigo Styles", l + winW() / 2, t + 6, 2.0f);
        g.drawCenteredString(font, "§7by Cartigoo", l + winW() / 2, t + 28, 0xFFFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int y = t + 46 + i * 22;
            boolean hover = mouseX >= l + 6 && mouseX < l + 98 && mouseY >= y && mouseY < y + 20;
            Theme.card(g, l + 6, y, 92, 20, hover, i == tab);
            Art.item(g, new ItemStack(tabIcon(i)), l + 17, y + 10, 0.9f);
            g.drawString(font, TABS[i], l + 28, y + 6, 0xFFFFFFFF);
        }
        int x = l + 104;
        int w = winW() - 122;
        for (int i = 0; i < visibleRows() && scroll + i < entries.size(); i++) {
            Entry e = entries.get(scroll + i);
            int y = t + 46 + i * ROW;
            if (e.header) {
                g.drawString(font, "§l" + e.label, x + 4, y + ROW - 13, 0xFFFFFFFF);
                continue;
            }
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y + 1 && mouseY < y + ROW - 1;
            Theme.box(g, x, y + 1, w, ROW - 2, hover ? 0x48FFFFFF : 0x28FFFFFF);
            int[][] px = e.preview == null ? null : e.preview.get();
            if (px != null) {
                paint(g, px, x + 4, y + 2, 2);
            } else if (e.preview == null) {
                Art.item(g, new ItemStack(rowIcon(e.label)), x + 20, y + 18, 1.7f);
            }
            int textX = x + 42;
            if (e.swatches) {
                g.drawString(font, e.label, textX, y + 14, 0xFFFFFFFF);
            } else if (e.step != null) {
                g.drawString(font, e.label, textX, y + 14, 0xFFFFFFFF);
                g.drawCenteredString(font, "§e" + e.value.get(), x + w - 67, y + 13, 0xFFFFFFFF);
            } else {
                g.drawString(font, e.label, textX, y + 14, 0xFFFFFFFF);
            }
            if (e.swatches) {
                for (int c = 0; c < COLORS.length; c++) {
                    int sx = x + w - 4 - (COLORS.length - c) * 22;
                    Theme.box(g, sx, y + 8, 18, 18, RGB[c]);
                    int number = colorNumber(RGB[c]);
                    if (number > 0) {
                        Theme.outline(g, sx - 1, y + 7, 20, 20, 0xFFFFFFFF);
                        g.drawCenteredString(font, String.valueOf(number), sx + 9, y + 13, 0xFF000000);
                    }
                }
            }
        }
        for (Tile tile : tiles) {
            boolean hover = mouseX >= tile.x && mouseX < tile.x + tile.w && mouseY >= tile.y && mouseY < tile.y + tile.h;
            Theme.card(g, tile.x, tile.y, tile.w, tile.h, hover, false);
            g.drawCenteredString(font, tile.label, tile.x + tile.w / 2, tile.y + (tile.h - 8) / 2, 0xFFFFFFFF);
        }
        g.drawCenteredString(font, status, l + winW() / 2 + 6, t + winH() - 36, 0xFF7CFF7C);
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

    // Totem und Crystal aus einem oeffentlichen Paket ueberschreiben die Cartigo-Versionen
    private void writePublic(Path root) throws IOException {
        Path textures = root.resolve("assets/minecraft/textures");
        int totem = Extra.get("totemPack", 3);
        if (totem > 0) copyPublic(textures, totem, "item/totem_of_undying.png");
        int pack = Extra.get("crystalPack", 3);
        if (pack > 0) {
            copyPublic(textures, pack, "item/end_crystal.png");
            copyPublic(textures, pack, "entity/end_crystal/end_crystal.png");
        }
    }

    private static void copyPublic(Path textures, int pack, String name) throws IOException {
        try (InputStream in = StyleScreen.class.getResourceAsStream("/public/" + PACK_DIR[pack] + "/" + name)) {
            if (in == null) return;
            Path out = textures.resolve(name);
            Files.createDirectories(out.getParent());
            Files.copy(in, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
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
            writePublic(root);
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
