package cartigo;

import java.util.ArrayList;
import java.util.List;
import com.mojang.math.Transformation;
import cartigo.mixin.BlockDisplayAccessor;
import cartigo.mixin.DisplayAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// Feste 3D-Teile fuer Kopf und Ruecken, gebaut aus kleinen Block-Anzeigen (nur auf meinem Bildschirm)
final class Models {
    // Mitte, Groesse und Drehung im Raum des Spielers: x = Seite, y = ueber den Fuessen, z = nach vorne
    private record Part(Block block, Vector3f center, Vector3f size, Quaternionf rot, boolean glow) {}

    private final List<Display.BlockDisplay> entities = new ArrayList<>();
    String key = "";
    private static int nextId = -3_000_000;

    private static Part part(Block b, double x, double y, double z, double sx, double sy, double sz) {
        return new Part(b, new Vector3f((float) x, (float) y, (float) z),
            new Vector3f((float) sx, (float) sy, (float) sz), new Quaternionf(), false);
    }

    private static List<Part> build(int head, int back, int color, int ticks, boolean crouch) {
        Block[] concrete = {Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.RED_CONCRETE, Blocks.LIME_CONCRETE,
            Blocks.PINK_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE};
        List<Part> parts = new ArrayList<>();
        double top = crouch ? 1.55 : 1.9; // Oberkante vom Kopf
        if (head == 1) { // Heiligenschein
            for (int i = 0; i < 14; i++) {
                float w = (float) (i * Math.PI * 2 / 14);
                parts.add(new Part(Blocks.GOLD_BLOCK,
                    new Vector3f((float) Math.cos(w) * 0.3F, (float) top + 0.24F, (float) Math.sin(w) * 0.3F),
                    new Vector3f(0.07F, 0.055F, 0.15F), new Quaternionf().rotateY(-w), true));
            }
        } else if (head == 2) { // Weihnachtsmuetze
            parts.add(part(Blocks.WHITE_WOOL, 0, top + 0.02, 0, 0.58, 0.1, 0.58));
            parts.add(part(Blocks.RED_WOOL, 0, top + 0.13, -0.01, 0.48, 0.13, 0.48));
            parts.add(part(Blocks.RED_WOOL, 0, top + 0.25, -0.05, 0.36, 0.13, 0.36));
            parts.add(part(Blocks.RED_WOOL, 0, top + 0.36, -0.12, 0.24, 0.12, 0.24));
            parts.add(part(Blocks.RED_WOOL, 0, top + 0.40, -0.25, 0.14, 0.11, 0.18));
            parts.add(part(Blocks.WHITE_WOOL, 0, top + 0.37, -0.39, 0.15, 0.15, 0.15));
        } else if (head == 3) { // Krone
            double y = top + 0.06;
            for (int s = -1; s <= 1; s += 2) {
                parts.add(part(Blocks.GOLD_BLOCK, s * 0.25, y, 0, 0.05, 0.11, 0.55));
                parts.add(part(Blocks.GOLD_BLOCK, 0, y, s * 0.25, 0.45, 0.11, 0.05));
                parts.add(part(concrete[color], 0, y, s * 0.28, 0.08, 0.07, 0.03));
                for (int t = -1; t <= 1; t++) {
                    parts.add(part(Blocks.GOLD_BLOCK, s * 0.25, y + 0.1, t * 0.21, 0.055, 0.11, 0.08));
                    if (t == 0) parts.add(part(Blocks.GOLD_BLOCK, 0, y + 0.1, s * 0.25, 0.08, 0.11, 0.055));
                }
            }
        } else if (head == 4) { // Hoerner
            for (int s = -1; s <= 1; s += 2) {
                parts.add(part(Blocks.RED_CONCRETE, s * 0.24, top + 0.02, 0.05, 0.13, 0.12, 0.13));
                parts.add(part(Blocks.RED_CONCRETE, s * 0.29, top + 0.11, 0.05, 0.09, 0.11, 0.09));
                parts.add(part(Blocks.RED_NETHER_BRICKS, s * 0.31, top + 0.21, 0.05, 0.05, 0.11, 0.05));
            }
        }
        if (back > 0) {
            Block feather = back == 1 ? Blocks.WHITE_CONCRETE : back == 2 ? Blocks.BLACK_CONCRETE
                : back == 3 ? Blocks.PACKED_ICE : concrete[color];
            Block bone = back == 1 ? Blocks.SNOW_BLOCK : back == 2 ? Blocks.RED_CONCRETE
                : back == 3 ? Blocks.BLUE_ICE : concrete[color];
            float[] angle = {48, 32, 17, 2, -14, -30, -48};
            float[] length = {0.8F, 1.0F, 0.95F, 0.82F, 0.68F, 0.54F, 0.42F};
            float flap = (float) (0.32 + Math.sin(ticks * 0.17) * 0.2);
            float rootY = crouch ? 1.05F : 1.3F;
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < angle.length; i++) {
                    float a = (float) Math.toRadians(angle[i]);
                    Quaternionf rot = new Quaternionf().rotateY(s * flap).rotateZ(s > 0 ? a : (float) Math.PI - a);
                    Vector3f center = rot.transform(new Vector3f(length[i] / 2, 0, 0))
                        .add(s * 0.09F, rootY - i * 0.02F, -0.19F - i * 0.004F);
                    parts.add(new Part(i < 2 ? bone : feather, center,
                        new Vector3f(length[i], i < 2 ? 0.11F : 0.13F, 0.035F), rot, back == 3));
                }
            }
        }
        return parts;
    }

    void update(ClientLevel level, Player p, int head, int back, int color, int ticks) {
        List<Part> parts = build(head, back, color, ticks, p.isCrouching());
        String wanted = head + " " + back + " " + color;
        boolean fresh = !wanted.equals(key) || entities.size() != parts.size()
            || entities.stream().anyMatch(Entity::isRemoved);
        if (fresh) {
            clear(level);
            key = wanted;
        }
        float yaw = p.yBodyRot;
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            Display.BlockDisplay d;
            if (fresh) {
                d = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
                d.setId(nextId--);
                ((BlockDisplayAccessor) d).cartigo$setBlockState(part.block().defaultBlockState());
                if (part.glow()) ((DisplayAccessor) d).cartigo$setBrightness(Brightness.FULL_BRIGHT);
                d.setPos(p.getX(), p.getY(), p.getZ());
                d.setYRot(yaw);
                entities.add(d);
            } else {
                d = entities.get(i);
                d.setPos(p.getX(), p.getY(), p.getZ());
                d.setYRot(yaw);
            }
            Vector3f half = part.rot().transform(new Vector3f(part.size()).mul(0.5F));
            ((DisplayAccessor) d).cartigo$setTransformation(new Transformation(
                new Vector3f(part.center()).sub(half), part.rot(), part.size(), new Quaternionf()));
            if (fresh) level.addEntity(d);
        }
    }

    void clear(ClientLevel level) {
        for (Display.BlockDisplay d : entities) level.removeEntity(d.getId(), Entity.RemovalReason.DISCARDED);
        entities.clear();
        key = "";
    }
}
