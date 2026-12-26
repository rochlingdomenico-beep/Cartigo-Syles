package cartigo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

// Die vier neuen Menues
final class ExtraMenus {
    private ExtraMenus() {}

    private static OptionsScreen.Row cycle(String name, String key, String[] values) {
        return new OptionsScreen.Row(() -> name + ": §b" + values[Extra.get(key, values.length)],
            () -> Extra.next(key, values.length), null);
    }

    private static OptionsScreen.Row button(String label, Runnable run) {
        return new OptionsScreen.Row(() -> label, run, null);
    }

    static Screen kills(Screen parent) {
        String[] onOff = {"Aus", "An"};
        return new OptionsScreen(parent, "Kill-Effekte", () -> "Klick zum Umschalten. Nur du siehst sie.", List.of(
            cycle("Effekt", "killFx", KillEffects.NAMES),
            cycle("Auch bei Mobs", "killMobs", onOff),
            button("Testen", () -> {
                Minecraft.getInstance().setScreen(null);
                KillEffects.test();
            })));
    }

    static Screen cosmetics(Screen parent) {
        String[] onOff = {"Aus", "An"};
        return new OptionsScreen(parent, "Cosmetics",
            () -> Share.on() ? "Teilen an: deine UUID und Auswahl gehen an ntfy.sh" : "Freunde sehen es erst, wenn Teilen an ist",
            List.of(
                cycle("Kopf", "cosHead", Cosmetics.HEAD),
                cycle("Rücken", "cosBack", Cosmetics.BACK),
                cycle("Schulter", "cosPet", Cosmetics.PET),
                cycle("Aura", "cosAura", Cosmetics.AURA),
                cycle("Farbe", "cosColor", Cosmetics.COLORS),
                cycle("Teilen", "share", onOff),
                button("Ansehen (F5)", () -> {
                    Minecraft.getInstance().setScreen(null);
                    Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                })));
    }

    static Screen keys(Screen parent) {
        String[] onOff = {"Aus", "An"};
        return new OptionsScreen(parent, "Tasten-Anzeige", () -> "WASD, Maus mit CPS, Leertaste, Schleichen", List.of(
            cycle("Anzeige", "keys", onOff),
            cycle("Ort", "keysPos", Keystrokes.POS),
            cycle("Größe", "keysSize", Keystrokes.SIZE),
            cycle("Farbe", "keysColor", Keystrokes.COLOR)));
    }

    static Screen items(StyleScreen parent) {
        List<OptionsScreen.Row> rows = new ArrayList<>();
        for (int i = 0; i < ItemLooks.ITEMS.length; i++) {
            int n = i;
            rows.add(new OptionsScreen.Row(
                () -> ItemLooks.ITEMS[n] + ": §b" + ItemLooks.STYLES[Extra.get(ItemLooks.KEYS[n], ItemLooks.STYLES.length)],
                () -> Extra.next(ItemLooks.KEYS[n], ItemLooks.STYLES.length),
                () -> ItemLooks.preview(n)));
        }
        rows.add(button("§lAnwenden", parent::apply));
        return new OptionsScreen(parent, "Item-Designs", () -> "Erst Farben wählen, dann Anwenden", rows);
    }
}
