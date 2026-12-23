package cartigo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Flappy Bird mit einer Minecraft-Biene
public class FlappyScreen extends Screen {
    private static final String[] BEE = {
        "...WW.WW....",
        "...WWWWW....",
        ".YYBYYBYYYY.",
        "YYYBYYBYYKY.",
        "YYYBYYBYYKYY",
        "YYYBYYBYYYPP",
        ".YYBYYBYYYY.",
        "..B..B..B...",
    };
    private static final int W = 320;
    private static final int H = 150;
    private static final int GAP = 52;

    private final Screen parent;
    private final Random random = new Random();
    private final double[] pipeX = new double[3];
    private final int[] gapY = new int[3];
    private final boolean[] passed = new boolean[3];
    private double y;
    private double speed;
    private int score;
    private static int best = -1;
    private boolean running = false;
    private boolean dead = false;
    private long lastTime = System.nanoTime();
    private long deadAt = 0;

    public FlappyScreen(Screen parent) {
        super(Component.literal("Flappy Bee"));
        this.parent = parent;
        if (best < 0) best = load();
        reset();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private void reset() {
        y = H / 2.0;
        speed = 0;
        score = 0;
        dead = false;
        running = false;
        for (int i = 0; i < 3; i++) {
            pipeX[i] = W + i * 120;
            gapY[i] = 16 + random.nextInt(H - GAP - 44);
            passed[i] = false;
        }
    }

    @Override
    protected void init() {
        Button field = Button.builder(Component.literal("Fliegen"), b -> flap())
            .bounds(width / 2 - W / 2, height / 2 - 72, W, H).build();
        addWidget(field);
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
            .bounds(width / 2 - 50, height / 2 + 84, 100, 20).build());
        setInitialFocus(field); // damit auch die Leertaste geht
    }

    private void flap() {
        if (dead) {
            if (System.currentTimeMillis() - deadAt > 500) reset();
            return;
        }
        running = true;
        speed = -135;
    }

    private void update(double dt) {
        speed += 420 * dt;
        y += speed * dt;
        for (int i = 0; i < 3; i++) {
            pipeX[i] -= (80 + Math.min(score, 30) * 1.5) * dt;
            if (pipeX[i] < -26) {
                pipeX[i] += 360;
                gapY[i] = 16 + random.nextInt(H - GAP - 44);
                passed[i] = false;
            }
            if (!passed[i] && pipeX[i] + 26 < 60) {
                passed[i] = true;
                score++;
            }
            boolean inPipe = 60 + 22 > pipeX[i] && 60 < pipeX[i] + 26;
            if (inPipe && (y < gapY[i] || y + 14 > gapY[i] + GAP)) die();
        }
        if (y < 0) {
            y = 0;
            speed = 0;
        }
        if (y + 14 > H - 14) die();
    }

    private void die() {
        if (dead) return;
        dead = true;
        deadAt = System.currentTimeMillis();
        if (score > best) {
            best = score;
            try {
                Files.writeString(file(), String.valueOf(best));
            } catch (IOException e) {
                // Rekord gilt dann nur bis zum Neustart
            }
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cartigo_flappy.txt");
    }

    private static int load() {
        try {
            return Files.exists(file()) ? Integer.parseInt(Files.readString(file()).trim()) : 0;
        } catch (IOException | NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastTime) / 1e9);
        lastTime = now;
        if (running && !dead) update(dt);

        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "§lFlappy Bee", cx, top + 9, 0xFFFFFFFF);
        int x0 = cx - W / 2;
        int y0 = height / 2 - 72;
        g.enableScissor(x0, y0, x0 + W, y0 + H);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFF7EC8F0);
        for (int i = 0; i < 3; i++) {
            int px = x0 + (int) pipeX[i];
            pipe(g, px, y0, y0 + gapY[i], true);
            pipe(g, px, y0 + gapY[i] + GAP, y0 + H, false);
        }
        g.fill(x0, y0 + H - 14, x0 + W, y0 + H - 10, 0xFF5DB043);
        g.fill(x0, y0 + H - 10, x0 + W, y0 + H, 0xFF86603A);
        for (int r = 0; r < BEE.length; r++) {
            for (int c = 0; c < BEE[r].length(); c++) {
                char k = BEE[r].charAt(c);
                if (k == '.') continue;
                int color = k == 'Y' ? 0xFFF4C531 : k == 'B' ? 0xFF4A321C : k == 'W' ? 0xFFE8F6FF
                    : k == 'K' ? 0xFF111111 : 0xFFE58F8F;
                int px = x0 + 60 + c * 2;
                int py = y0 + (int) y + r * 2 - 1;
                g.fill(px, py, px + 2, py + 2, color);
            }
        }
        g.drawCenteredString(font, "§l" + score, cx, y0 + 8, 0xFFFFFFFF);
        if (dead) {
            g.drawCenteredString(font, "§c§lAutsch! §fPunkte: " + score + "  Rekord: " + best, cx, y0 + 60, 0xFFFFFFFF);
            g.drawCenteredString(font, "Klicken für neues Spiel", cx, y0 + 74, 0xFFFFFFFF);
        } else if (!running) {
            g.drawCenteredString(font, "Klicken oder Leertaste zum Fliegen", cx, y0 + 40, 0xFFFFFFFF);
            g.drawCenteredString(font, "Rekord: " + best, cx, y0 + 54, 0xFFFFD35C);
        }
        g.disableScissor();
    }

    private void pipe(GuiGraphics g, int x, int from, int to, boolean capBottom) {
        g.fill(x, from, x + 26, to, 0xFF3E8E2E); // Kaktus
        g.fill(x + 4, from, x + 8, to, 0xFF5DB043);
        for (int y = from + 4; y < to - 2; y += 10) {
            g.fill(x + 14, y, x + 16, y + 2, 0xFF1E4A16);
        }
        int cap = capBottom ? to - 6 : from;
        g.fill(x - 3, cap, x + 29, cap + 6, 0xFF2E6E22);
    }
}
