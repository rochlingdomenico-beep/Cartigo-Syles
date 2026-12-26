package cartigo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

// Cosmetics mit anderen Nutzern der Mod teilen, ueber den freien Dienst ntfy.sh.
// Gesendet werden nur die Spieler-UUID und die gewaehlten Cosmetics, und nur wenn "Teilen" an ist.
public final class Share {
    private static final String URL = "https://ntfy.sh/cartigo-styles-cosmetics-v1";
    private static final Pattern MESSAGE = Pattern.compile(
        "c1 ([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}) (\\d) (\\d) (\\d) (\\d) (\\d)");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    public static final Map<UUID, int[]> OTHERS = new ConcurrentHashMap<>();
    private static String sent = "";
    private static long sentAt;
    private static long polledAt;

    private Share() {}

    public static boolean on() {
        return Extra.get("share", 2) == 1;
    }

    public static void tick(Minecraft mc) {
        if (!on()) {
            OTHERS.clear();
            sent = "";
            return;
        }
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        if (now - polledAt > 60_000) {
            polledAt = now;
            HttpRequest get = HttpRequest.newBuilder(URI.create(URL + "/json?poll=1&since=12h"))
                .timeout(Duration.ofSeconds(15)).build();
            HTTP.sendAsync(get, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
                if (response.statusCode() != 200) return;
                Matcher m = MESSAGE.matcher(response.body()); // neueste stehen hinten und gewinnen
                while (m.find()) {
                    int[] look = new int[5];
                    for (int i = 0; i < 5; i++) look[i] = Integer.parseInt(m.group(i + 2));
                    OTHERS.put(UUID.fromString(m.group(1)), look);
                }
            }).exceptionally(e -> null);
        }
        int[] l = Cosmetics.mine();
        String body = "c1 " + mc.player.getUUID() + " " + l[0] + " " + l[1] + " " + l[2] + " " + l[3] + " " + l[4];
        // bei Aenderung (fruehestens nach 20 s), sonst alle 30 Minuten
        if (now - sentAt > (body.equals(sent) ? 30 * 60_000L : 20_000L)) {
            sent = body;
            sentAt = now;
            HttpRequest post = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HTTP.sendAsync(post, HttpResponse.BodyHandlers.discarding()).exceptionally(e -> null);
        }
    }
}
