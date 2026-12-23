package cartigo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Erkennt Zahlungs-Meldungen des Servers (ohne Minecraft-Klassen)
public final class AuctionParser {
    public record Payment(String name, double amount) {}

    private static final String NAME = "(?<name>[.*]?\\w{3,16})";
    private static final String MONEY = "\\$?\\s?(?<amount>\\d[\\d.,]*(?:\\s?(?:[kKmMbBtT]|Mio\\.?|Mrd\\.?)(?![a-zA-Z]))?)\\s?(?:\\$|€|Coins|Geld)?";
    // Nur erlaubte Server-Vorsaetze, damit Spieler-Chat nicht als Zahlung zaehlt
    private static final String START = "^(?:[\\[(]?(?:money|geld|economy|eco|server|system|hugosmp|smp|bank|pay)[\\])]?\\s*[»|:\\-]?\\s*)?";
    private static final List<Pattern> PATTERNS = new ArrayList<>();

    static {
        add(NAME + " hat dir " + MONEY + " (?:gezahlt|bezahlt|gesendet|überwiesen|geschickt|gegeben|gepayt)");
        add("du hast " + MONEY + " von " + NAME + " (?:erhalten|bekommen)");
        add("du hast " + MONEY + " (?:erhalten|bekommen) von " + NAME);
        add(NAME + " (?:has )?(?:paid|sent) you " + MONEY);
        add("you (?:have )?received " + MONEY + " from " + NAME);
        add("\\+\\s?" + MONEY + " (?:von|from) " + NAME);
    }

    private AuctionParser() {}

    private static void add(String body) {
        PATTERNS.add(Pattern.compile(START + body + "[.!]?$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
    }

    public static Payment parse(String message) {
        String text = message.replaceAll("§.", "").trim();
        for (Pattern p : PATTERNS) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                double amount = amount(m.group("amount"));
                if (amount > 0) return new Payment(m.group("name"), amount);
            }
        }
        return null;
    }

    // "1.000.000", "1M", "1,5 Mio", "500k"; -1 wenn unlesbar
    public static double amount(String text) {
        String s = text.toLowerCase(Locale.ROOT).replace("$", "").replace(" ", "");
        double factor = 1;
        String[][] units = {{"mio.", "6"}, {"mio", "6"}, {"mrd.", "9"}, {"mrd", "9"},
            {"k", "3"}, {"m", "6"}, {"b", "9"}, {"t", "12"}};
        for (String[] u : units) {
            if (s.endsWith(u[0])) {
                s = s.substring(0, s.length() - u[0].length());
                factor = Math.pow(10, Integer.parseInt(u[1]));
                break;
            }
        }
        if (s.matches("\\d{1,3}([.,]\\d{3})+") && factor == 1) {
            s = s.replace(".", "").replace(",", "");        // Tausender-Punkte
        } else if (s.matches("\\d{1,3}(,\\d{3})+\\.\\d+")) {
            s = s.replace(",", "");                          // 1,000.50
        } else if (s.matches("\\d{1,3}(\\.\\d{3})+,\\d+")) {
            s = s.replace(".", "").replace(",", ".");        // 1.000,50
        } else {
            s = s.replace(",", ".");
        }
        try {
            return Double.parseDouble(s) * factor;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String format(double v) {
        String[] unit = {"", "k", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < unit.length - 1) {
            v /= 1000;
            i++;
        }
        String n = String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return n + unit[i];
    }
}
