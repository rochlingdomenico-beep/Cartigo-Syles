package cartigo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

// Auktions-Helfer: zaehlt Zahlungen, gibt aber selbst weder Geld noch Items weg
public final class Auction {
    public enum State { IDLE, RUNNING, ENDED }

    private static final long LAST_SECONDS = 30_000L;

    public static State state = State.IDLE;
    public static double minBid = 1_000_000;
    public static int minutes = 2;
    public static int extraSeconds = 30;
    public static boolean announce = true;
    public static int version = 0; // das Menue baut sich neu, wenn sich das aendert
    public static ItemStack item = ItemStack.EMPTY;
    public static String unknown = ""; // letzte Geld-Meldung, die nicht erkannt wurde
    private static final Map<String, Double> BIDS = new LinkedHashMap<>();
    private static String leader = null;
    private static long end;

    private Auction() {}

    public static void start(ItemStack held) {
        item = held.copy();
        BIDS.clear();
        leader = null;
        unknown = "";
        end = System.currentTimeMillis() + minutes * 60_000L;
        state = State.RUNNING;
        version++;
        say("AUKTION: " + itemName() + " | Mindestgebot " + AuctionParser.format(minBid)
            + " | " + minutes + " Min | Bieten: /pay " + myName() + " <Betrag>");
    }

    public static void cancel() {
        boolean wasRunning = state == State.RUNNING;
        state = BIDS.isEmpty() ? State.IDLE : State.ENDED;
        leader = null; // abgebrochen: alle bekommen ihr Geld zurueck
        version++;
        if (wasRunning) say("AUKTION abgebrochen: " + itemName());
    }

    public static void finish() {
        if (state != State.RUNNING) return;
        state = State.ENDED;
        version++;
        if (leader == null) {
            say("AUKTION vorbei: kein Gebot für " + itemName());
            info("§eAuktion vorbei: kein gültiges Gebot.");
        } else {
            say("AUKTION vorbei! " + leader + " gewinnt " + itemName() + " für " + AuctionParser.format(BIDS.get(leader)));
            info("§aAuktion vorbei! Gewinner: " + leader);
        }
    }

    public static void message(String text) {
        if (state != State.RUNNING) return;
        AuctionParser.Payment p = AuctionParser.parse(text);
        if (p == null) {
            String lower = text.toLowerCase(java.util.Locale.ROOT);
            if ((text.contains("$") || lower.contains("gezahlt") || lower.contains("erhalten")
                    || lower.contains("paid")) && !text.contains("AUKTION")) {
                unknown = text.replaceAll("§.", "");
                version++;
            }
            return;
        }
        double total = BIDS.merge(p.name(), p.amount(), Double::sum);
        boolean leads = total >= minBid && (leader == null || leader.equals(p.name()) || total > BIDS.get(leader));
        if (leads) {
            leader = p.name();
            if (extraSeconds > 0 && end - System.currentTimeMillis() < LAST_SECONDS) {
                end += extraSeconds * 1000L;
                say("Neues Höchstgebot kurz vor Ende: +" + extraSeconds + " Sekunden!");
            }
            info("§a" + p.name() + " führt mit " + AuctionParser.format(total));
        } else {
            info("§e" + p.name() + ": " + AuctionParser.format(total));
        }
        version++;
    }

    // falls eine Zahlung falsch erkannt wurde
    public static void remove(String name) {
        BIDS.remove(name);
        if (name.equals(leader)) {
            leader = BIDS.entrySet().stream().filter(e -> e.getValue() >= minBid)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        }
        version++;
    }

    public static void tick(Minecraft client) {
        if (state != State.RUNNING) return;
        if (System.currentTimeMillis() >= end) finish();
    }

    public static long secondsLeft() {
        return Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
    }

    public static String leader() {
        return leader;
    }

    public static double bid(String name) {
        return BIDS.getOrDefault(name, 0.0);
    }

    public static List<String> bidders() {
        List<String> names = new ArrayList<>(BIDS.keySet());
        names.sort(Comparator.comparingDouble((String n) -> BIDS.get(n)).reversed());
        return names;
    }

    public static String itemName() {
        String name = item.getHoverName().getString().replaceAll("§.", "");
        return item.getCount() > 1 ? item.getCount() + "x " + name : name;
    }

    private static String myName() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? "mich" : mc.player.getName().getString();
    }

    private static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (announce && mc.player != null) {
            mc.player.connection.sendChat(text.length() > 250 ? text.substring(0, 250) : text);
        }
    }

    private static void info(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }
}
