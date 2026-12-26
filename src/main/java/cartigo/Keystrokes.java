package cartigo;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

// Tasten-Anzeige: WASD, Leertaste, Schleichen und Maus mit Klicks pro Sekunde
public final class Keystrokes {
    public static final String[] POS = {"Oben rechts", "Oben links", "Mitte rechts", "Mitte links",
        "Unten rechts", "Unten links"};
    public static final String[] SIZE = {"Normal", "Groß", "Klein"};
    public static final String[] COLOR = {"Blau", "Weiß", "Lila", "Rot", "Grün"};
    private static final int[] RGB = {0x3C8CFF, 0xFFFFFF, 0x9B4DE0, 0xE03838, 0x3FD14A};
    private static final float[] SCALE = {1.0F, 1.35F, 0.75F};
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean wasLeft;
    private static boolean wasRight;

    private Keystrokes() {}

    private static int cps(ArrayDeque<Long> clicks, boolean down, boolean was) {
        long now = System.currentTimeMillis();
        if (down && !was) clicks.add(now);
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        return clicks.size();
    }

    public static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || Extra.get("keys", 2) != 1) return;
        boolean l = mc.options.keyAttack.isDown();
        boolean r = mc.options.keyUse.isDown();
        int lc = cps(LEFT, l, wasLeft);
        int rc = cps(RIGHT, r, wasRight);
        wasLeft = l;
        wasRight = r;

        float s = SCALE[Extra.get("keysSize", SIZE.length)];
        int w = 70;
        int h = 80;
        int pos = Extra.get("keysPos", POS.length);
        float x = pos % 2 == 0 ? g.guiWidth() - w * s - 4 : 4;
        float y = pos < 2 ? 24 : pos < 4 ? (g.guiHeight() - h * s) / 2 : g.guiHeight() - h * s - 4;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        int rgb = RGB[Extra.get("keysColor", COLOR.length)];
        key(g, mc, 24, 0, 22, 20, "W", mc.options.keyUp.isDown(), rgb);
        key(g, mc, 0, 22, 22, 20, "A", mc.options.keyLeft.isDown(), rgb);
        key(g, mc, 24, 22, 22, 20, "S", mc.options.keyDown.isDown(), rgb);
        key(g, mc, 48, 22, 22, 20, "D", mc.options.keyRight.isDown(), rgb);
        key(g, mc, 0, 44, 34, 18, "L " + lc, l, rgb);
        key(g, mc, 36, 44, 34, 18, "R " + rc, r, rgb);
        key(g, mc, 0, 64, 46, 14, "―――", mc.options.keyJump.isDown(), rgb);
        key(g, mc, 48, 64, 22, 14, "⇧", mc.options.keyShift.isDown(), rgb);
        g.pose().popMatrix();
    }

    private static void key(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, String label,
            boolean down, int rgb) {
        Theme.box(g, x, y, w, h, down ? 0xDD000000 | rgb : 0x77081830);
        Theme.outline(g, x, y, w, h, 0xAA000000 | rgb);
        g.drawCenteredString(mc.font, label, x + w / 2, y + (h - 8) / 2,
            down && rgb == 0xFFFFFF ? 0xFF102040 : 0xFFFFFFFF);
    }
}
