package cartigo;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ChessScreen extends Screen {
    // Figuren als Pixel-Bilder: Bauer, Springer, Laeufer, Turm, Dame, Koenig
    private static final String[][] ART = {
        {"..........", "....##....", "...####...", "...####...", "....##....", "...####...", "...####...", "..######..", ".########.", ".........."},
        {"..........", "....##....", "...#####..", "..##.###..", ".#######..", ".###.###..", "....####..", "...#####..", ".########.", ".........."},
        {"....##....", "...##.#...", "...#.##...", "...####...", "...####...", "....##....", "...####...", "..######..", ".########.", ".........."},
        {"..........", ".##.##.##.", ".########.", "..######..", "...####...", "...####...", "...####...", "..######..", ".########.", ".........."},
        {"#...##...#", "#...##...#", "##..##..##", "###.##.###", ".########.", "..######..", "..######..", "..######..", ".########.", ".........."},
        {"....##....", "..######..", "....##....", ".##.##.##.", "##########", "##########", ".########.", "..######..", ".########.", ".........."},
    };

    private static Chess game = new Chess();
    private static boolean computer = true;
    private static int selected = -1;
    private static Chess.Move last = null;

    private final Screen parent;
    private List<Chess.Move> legal;
    private long thinkAt = 0;

    public ChessScreen(Screen parent) {
        super(Component.literal("Schach"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private int boardX() {
        return width / 2 - 162;
    }

    private int boardY() {
        return height / 2 - 72;
    }

    @Override
    protected void init() {
        legal = game.moves();
        for (int i = 0; i < 64; i++) {
            int square = i;
            addWidget(Button.builder(Component.literal("Feld"), b -> click(square))
                .bounds(boardX() + i % 8 * 22, boardY() + i / 8 * 22, 22, 22).build());
        }
        int x = width / 2 + 24;
        addRenderableWidget(Button.builder(Component.literal("Neues Spiel"), b -> {
            game = new Chess();
            selected = -1;
            last = null;
            rebuildWidgets();
        }).bounds(x, height / 2 + 10, 138, 20).build());
        addRenderableWidget(Button.builder(
            Component.literal(computer ? "Gegen: Computer" : "Gegen: Freund"), b -> {
                computer = !computer;
                rebuildWidgets();
            }).bounds(x, height / 2 + 34, 138, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
            .bounds(x, height / 2 + 82, 138, 20).build());
    }

    private void click(int square) {
        if (computer && game.turn < 0) return;
        for (Chess.Move m : legal) {
            if (m.from() == selected && m.to() == square) {
                move(m);
                return;
            }
        }
        selected = game.board[square] * game.turn > 0 ? square : -1;
    }

    private void move(Chess.Move m) {
        game.play(m);
        last = m;
        selected = -1;
        legal = game.moves();
        thinkAt = System.currentTimeMillis() + 350;
    }

    @Override
    public void tick() {
        if (computer && game.turn < 0 && !legal.isEmpty() && System.currentTimeMillis() >= thinkAt) {
            move(game.best());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = width / 2;
        int top = height / 2 - 100;
        Theme.window(g, cx - 170, top, 340, 214);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "§lSchach", cx, top + 9, 0xFFFFFFFF);
        for (int i = 0; i < 64; i++) {
            int x = boardX() + i % 8 * 22;
            int y = boardY() + i / 8 * 22;
            int color = (i / 8 + i % 8) % 2 == 0 ? 0xFFD9B98C : 0xFF8A5A36; // Birke und Fichte
            if (last != null && (last.from() == i || last.to() == i)) color = 0xFFC9C255;
            if (i == selected) color = 0xFF4FB84F;
            g.fill(x, y, x + 22, y + 22, color);
            int piece = game.board[i];
            if (piece != 0) piece(g, Math.abs(piece) - 1, x + 1, y + 1, piece > 0);
            for (Chess.Move m : legal) {
                if (m.from() == selected && m.to() == i) g.fill(x + 8, y + 8, x + 14, y + 14, 0xCC22AA22);
            }
        }
        String status;
        if (legal.isEmpty()) {
            status = !game.inCheck(game.turn) ? "§ePatt - unentschieden"
                : game.turn > 0 ? "§cMatt! Schwarz gewinnt" : "§aMatt! Weiß gewinnt";
        } else {
            status = (game.turn > 0 ? "Weiß ist dran" : "Schwarz ist dran") + (game.inCheck(game.turn) ? " §c(Schach!)" : "");
        }
        g.drawCenteredString(font, status, cx + 93, height / 2 - 50, 0xFFFFFFFF);
        g.drawCenteredString(font, "Du spielst Weiß (unten)", cx + 93, height / 2 - 34, 0xFFCCCCCC);
    }

    private void piece(GuiGraphics g, int type, int x, int y, boolean white) {
        int body = white ? 0xFFF7F7F7 : 0xFF222228;
        int edge = white ? 0xFF333333 : 0xFFBBBBBB;
        String[] art = ART[type];
        for (int pass = 0; pass < 2; pass++) {
            for (int r = 0; r < 10; r++) {
                for (int c = 0; c < 10; c++) {
                    if (art[r].charAt(c) != '#') continue;
                    int px = x + c * 2;
                    int py = y + r * 2;
                    if (pass == 0) g.fill(px - 1, py - 1, px + 3, py + 3, edge); // Rand
                    else g.fill(px, py, px + 2, py + 2, body);
                }
            }
        }
    }
}
