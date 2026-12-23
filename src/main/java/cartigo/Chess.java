package cartigo;

import java.util.ArrayList;
import java.util.List;

// Schach-Regeln und ein einfacher Computer-Gegner (ohne Minecraft-Klassen)
public final class Chess {
    // 1 Bauer, 2 Springer, 3 Laeufer, 4 Turm, 5 Dame, 6 Koenig; negativ = Schwarz
    public final int[] board = new int[64];
    public int turn = 1;
    private int castle = 15;     // 1,2 Weiss kurz/lang, 4,8 Schwarz kurz/lang
    private int passant = -1;

    public record Move(int from, int to, int special) {} // 1 Doppelschritt, 2 en passant, 3 Rochade

    private static final int[][] KNIGHT = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};
    private static final int[][] DIAG = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] LINE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[] VALUE = {0, 100, 320, 330, 500, 900, 0};

    public Chess() {
        int[] back = {4, 2, 3, 5, 6, 3, 2, 4};
        for (int c = 0; c < 8; c++) {
            board[c] = -back[c];          // Reihe 0 ist oben (Schwarz)
            board[8 + c] = -1;
            board[48 + c] = 1;
            board[56 + c] = back[c];
        }
    }

    private Chess(Chess o) {
        System.arraycopy(o.board, 0, board, 0, 64);
        turn = o.turn;
        castle = o.castle;
        passant = o.passant;
    }

    private boolean is(int r, int c, int piece) {
        return r >= 0 && r < 8 && c >= 0 && c < 8 && board[r * 8 + c] == piece;
    }

    private boolean attacked(int square, int by) {
        int r = square / 8;
        int c = square % 8;
        if (is(r + by, c - 1, by) || is(r + by, c + 1, by)) return true;
        for (int[] d : KNIGHT) if (is(r + d[0], c + d[1], 2 * by)) return true;
        for (int[][] dirs : new int[][][] {DIAG, LINE}) {
            int slider = dirs == DIAG ? 3 : 4;
            for (int[] d : dirs) {
                if (is(r + d[0], c + d[1], 6 * by)) return true;
                int y = r + d[0];
                int x = c + d[1];
                while (y >= 0 && y < 8 && x >= 0 && x < 8) {
                    int p = board[y * 8 + x];
                    if (p != 0) {
                        if (p == slider * by || p == 5 * by) return true;
                        break;
                    }
                    y += d[0];
                    x += d[1];
                }
            }
        }
        return false;
    }

    public boolean inCheck(int side) {
        for (int i = 0; i < 64; i++) if (board[i] == 6 * side) return attacked(i, -side);
        return false;
    }

    private void add(List<Move> list, int from, int r, int c) {
        if (r >= 0 && r < 8 && c >= 0 && c < 8 && board[r * 8 + c] * turn <= 0) {
            list.add(new Move(from, r * 8 + c, 0));
        }
    }

    public List<Move> moves() {
        List<Move> list = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            int p = board[i] * turn;
            if (p <= 0) continue;
            int r = i / 8;
            int c = i % 8;
            if (p == 1) {
                int y = r - turn;
                if (y < 0 || y > 7) continue;
                if (board[y * 8 + c] == 0) {
                    list.add(new Move(i, y * 8 + c, 0));
                    int y2 = r - 2 * turn;
                    if (r == (turn == 1 ? 6 : 1) && board[y2 * 8 + c] == 0) list.add(new Move(i, y2 * 8 + c, 1));
                }
                for (int x = c - 1; x <= c + 1; x += 2) {
                    if (x < 0 || x > 7) continue;
                    if (board[y * 8 + x] * turn < 0) list.add(new Move(i, y * 8 + x, 0));
                    else if (y * 8 + x == passant) list.add(new Move(i, passant, 2));
                }
            } else if (p == 2) {
                for (int[] d : KNIGHT) add(list, i, r + d[0], c + d[1]);
            } else if (p == 6) {
                for (int[] d : DIAG) add(list, i, r + d[0], c + d[1]);
                for (int[] d : LINE) add(list, i, r + d[0], c + d[1]);
                int home = turn == 1 ? 60 : 4;
                int bit = turn == 1 ? 1 : 4;
                if (i == home && !attacked(home, -turn)) {
                    if ((castle & bit) != 0 && board[home + 1] == 0 && board[home + 2] == 0
                            && board[home + 3] == 4 * turn && !attacked(home + 1, -turn)) {
                        list.add(new Move(i, home + 2, 3));
                    }
                    if ((castle & bit * 2) != 0 && board[home - 1] == 0 && board[home - 2] == 0
                            && board[home - 3] == 0 && board[home - 4] == 4 * turn && !attacked(home - 1, -turn)) {
                        list.add(new Move(i, home - 2, 3));
                    }
                }
            } else {
                for (int[][] dirs : new int[][][] {DIAG, LINE}) {
                    if (p == 3 && dirs == LINE || p == 4 && dirs == DIAG) continue;
                    for (int[] d : dirs) {
                        for (int k = 1; k < 8; k++) {
                            int y = r + d[0] * k;
                            int x = c + d[1] * k;
                            add(list, i, y, x);
                            if (y < 0 || y > 7 || x < 0 || x > 7 || board[y * 8 + x] != 0) break;
                        }
                    }
                }
            }
        }
        // Zuege, bei denen der eigene Koenig im Schach steht, sind verboten
        list.removeIf(m -> {
            Chess next = new Chess(this);
            next.play(m);
            return next.inCheck(turn);
        });
        return list;
    }

    public void play(Move m) {
        int piece = board[m.from];
        board[m.to] = piece;
        board[m.from] = 0;
        if (m.special == 2) board[m.to + 8 * turn] = 0;
        if (m.special == 3) {
            boolean shortSide = m.to > m.from;
            int rook = shortSide ? m.from + 3 : m.from - 4;
            board[shortSide ? m.from + 1 : m.from - 1] = board[rook];
            board[rook] = 0;
        }
        if (Math.abs(piece) == 1 && (m.to < 8 || m.to > 55)) board[m.to] = 5 * turn; // wird Dame
        passant = m.special == 1 ? (m.from + m.to) / 2 : -1;
        for (int s : new int[] {m.from, m.to}) {
            if (s == 60) castle &= ~3;
            if (s == 63) castle &= ~1;
            if (s == 56) castle &= ~2;
            if (s == 4) castle &= ~12;
            if (s == 7) castle &= ~4;
            if (s == 0) castle &= ~8;
        }
        turn = -turn;
    }

    private int score() {
        int sum = 0;
        for (int i = 0; i < 64; i++) {
            int p = board[i];
            if (p == 0) continue;
            int side = p > 0 ? 1 : -1;
            int type = p * side;
            int center = 6 - (int) (Math.abs(i / 8 - 3.5) + Math.abs(i % 8 - 3.5));
            int bonus = type == 6 || type == 4 ? 0 : center * (type == 5 ? 2 : 6);
            sum += side * (VALUE[type] + bonus);
        }
        return sum * turn;
    }

    private int search(int depth, int alpha, int beta) {
        if (depth == 0) return score();
        List<Move> list = moves();
        if (list.isEmpty()) return inCheck(turn) ? -100000 - depth : 0;
        list.sort((a, b) -> Math.abs(board[b.to]) - Math.abs(board[a.to]));
        for (Move m : list) {
            Chess next = new Chess(this);
            next.play(m);
            int value = -next.search(depth - 1, -beta, -alpha);
            if (value >= beta) return beta;
            if (value > alpha) alpha = value;
        }
        return alpha;
    }

    public Move best() {
        List<Move> list = moves();
        java.util.Collections.shuffle(list);
        Move best = null;
        int alpha = -1_000_000;
        for (Move m : list) {
            Chess next = new Chess(this);
            next.play(m);
            int value = -next.search(2, -1_000_000, -alpha);
            if (value > alpha) {
                alpha = value;
                best = m;
            }
        }
        return best;
    }
}
