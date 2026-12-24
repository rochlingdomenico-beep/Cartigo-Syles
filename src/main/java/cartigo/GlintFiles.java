package cartigo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

// Eigene Glints: liegen als <Name>.item.png und <Name>.armor.png im Ordner (ohne Minecraft-Klassen)
public final class GlintFiles {
    private static final int MAX_BYTES = 4_000_000;

    private GlintFiles() {}

    // .png oder Texturenpaket (.zip); gibt den Namen zurueck oder null, wenn kein Glint drin ist
    public static String importFile(Path source, Path folder) throws IOException {
        String file = source.getFileName().toString();
        String lower = file.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".zip") && !lower.endsWith(".png")) return null;
        String name = file.substring(0, file.length() - 4).replaceAll("§.", "")
            .replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
        if (name.isEmpty()) name = "Glint";
        byte[] item;
        byte[] armor;
        if (lower.endsWith(".png")) {
            try (InputStream in = Files.newInputStream(source)) {
                item = png(in);
            }
            armor = item;
        } else {
            try (ZipFile zip = new ZipFile(source.toFile())) {
                item = find(zip, "misc/enchanted_glint_item.png", "misc/enchanted_item_glint.png");
                armor = find(zip, "misc/enchanted_glint_armor.png", "misc/enchanted_glint_entity.png");
            }
            if (item == null) item = armor;
            if (armor == null) armor = item;
        }
        if (item == null) return null;
        Files.createDirectories(folder);
        Files.write(folder.resolve(name + ".item.png"), item);
        Files.write(folder.resolve(name + ".armor.png"), armor);
        return name;
    }

    private static byte[] find(ZipFile zip, String... endings) throws IOException {
        for (String ending : endings) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                if (!entry.getName().endsWith("assets/minecraft/textures/" + ending)) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    byte[] data = png(in);
                    if (data != null) return data;
                }
            }
        }
        return null;
    }

    private static byte[] png(InputStream in) throws IOException {
        byte[] data = in.readNBytes(MAX_BYTES + 1);
        boolean ok = data.length > 8 && data.length <= MAX_BYTES && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
        return ok ? data : null;
    }

    public static List<String> list(Path folder) {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(folder)) return names;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.item.png")) {
            for (Path p : files) {
                String n = p.getFileName().toString();
                names.add(n.substring(0, n.length() - ".item.png".length()));
            }
        } catch (IOException e) {
            names.clear();
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static void delete(Path folder, String name) throws IOException {
        Files.deleteIfExists(folder.resolve(name + ".item.png"));
        Files.deleteIfExists(folder.resolve(name + ".armor.png"));
    }
}
