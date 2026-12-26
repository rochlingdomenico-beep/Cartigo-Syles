package cartigo;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Cosmetics {
    public static final String[] KEYS = {"cosHead", "cosBack", "cosPet", "cosAura", "cosColor"};
    public static final String[] HEAD = {"Aus", "Heiligenschein", "Weihnachtsmütze", "Krone", "Teufelshörner"};
    public static final String[] BACK = {"Aus", "Engelsflügel", "Teufelsflügel", "Eisflügel", "Farbflügel"};
    public static final String[] PET = {"Aus", "Hund", "Katze", "Papagei"};
    public static final String[] AURA = {"Aus", "Schnee", "Herzen", "Sterne", "Ring"};
    public static final String[] COLORS = {"Blau", "Lila", "Rot", "Grün", "Pink", "Gold", "Weiß"};
    private static final int[] RGB = {0x3C8CFF, 0x9B4DE0, 0xE03838, 0x3FD14A, 0xF060B0, 0xFFC928, 0xF4F4F4};
    private static final int[] COUNT = {HEAD.length, BACK.length, PET.length, AURA.length, COLORS.length};

    // Fluegel von hinten gesehen (rechte Haelfte)
    private static final String[] WING = {
        "......XXX.",
        "...XXXXXXX",
        ".XXXXXXXXX",
        "XXXXXXXXX.",
        "XXXXXXX...",
        "XXXXXX....",
        "XXXX......",
        "XX........",
    };

    private record Pet(Mob mob, int type) {}

    private static final Map<UUID, Pet> PETS = new HashMap<>();
    private static ClientLevel world;
    private static int nextId = -2_000_000;
    private static int ticks;

    private Cosmetics() {}

    public static int[] mine() {
        int[] look = new int[5];
        for (int i = 0; i < 5; i++) look[i] = Extra.get(KEYS[i], COUNT[i]);
        return look;
    }

    private static int[] lookOf(Minecraft mc, Player p) {
        if (p == mc.player) return mine();
        int[] look = Share.OTHERS.get(p.getUUID());
        if (look == null) return null;
        int[] safe = new int[5];
        for (int i = 0; i < 5; i++) safe[i] = Math.floorMod(look[i], COUNT[i]);
        return safe;
    }

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            PETS.clear();
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        ticks++;
        Map<UUID, Pet> old = new HashMap<>(PETS);
        int shown = 0;
        for (Player p : mc.level.players()) {
            // Unsichtbare und Zuschauer bekommen nichts, damit nichts sie verraet
            if (p.isInvisible() || p.isSpectator() || !p.isAlive() || p.distanceToSqr(mc.player) > 40 * 40) continue;
            int[] look = lookOf(mc, p);
            if (look == null || shown++ >= 10) continue;
            boolean selfFirstPerson = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (!selfFirstPerson) draw(mc, p, look);
            if (look[2] > 0 && !selfFirstPerson) {
                pet(mc.level, p, look[2]);
                old.remove(p.getUUID());
            }
        }
        for (Iterator<Map.Entry<UUID, Pet>> it = old.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Pet> e = it.next();
            remove(mc.level, e.getValue());
            PETS.remove(e.getKey());
        }
    }

    private static void remove(ClientLevel level, Pet pet) {
        level.removeEntity(pet.mob().getId(), Entity.RemovalReason.DISCARDED);
    }

    // Tier auf der Schulter: existiert nur bei mir, man kann es nicht anklicken
    private static Mob create(ClientLevel level, int type) {
        if (type == 1) {
            Wolf wolf = new Wolf(EntityType.WOLF, level) {
                @Override
                public boolean isPickable() {
                    return false;
                }
            };
            wolf.setInSittingPose(true);
            return wolf;
        }
        if (type == 2) {
            Cat cat = new Cat(EntityType.CAT, level) {
                @Override
                public boolean isPickable() {
                    return false;
                }
            };
            cat.setInSittingPose(true);
            return cat;
        }
        return new Parrot(EntityType.PARROT, level) {
            @Override
            public boolean isPickable() {
                return false;
            }
        };
    }

    private static void pet(ClientLevel level, Player p, int type) {
        Pet pet = PETS.get(p.getUUID());
        if (pet != null && (pet.type() != type || pet.mob().isRemoved())) {
            remove(level, pet);
            pet = null;
        }
        float yaw = p.yBodyRot;
        double rad = Math.toRadians(yaw);
        double side = 0.36;
        double x = p.getX() - Math.cos(rad) * side;
        double z = p.getZ() - Math.sin(rad) * side;
        double y = p.getY() + (p.isCrouching() ? 1.15 : 1.4);
        if (pet == null) {
            Mob mob = create(level, type);
            mob.setId(nextId--);
            mob.setNoGravity(true);
            mob.noPhysics = true;
            mob.blocksBuilding = false;
            mob.setSilent(true);
            var scale = mob.getAttribute(Attributes.SCALE);
            if (scale != null) scale.setBaseValue(type == 3 ? 0.7 : 0.42);
            mob.setPos(x, y, z);
            level.addEntity(mob);
            pet = new Pet(mob, type);
            PETS.put(p.getUUID(), pet);
        }
        Mob mob = pet.mob();
        mob.setPos(x, y, z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.setOnGround(true);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = p.yHeadRot;
    }

    private static void dot(Minecraft mc, ParticleOptions options, double x, double y, double z, int life) {
        Particle particle = mc.particleEngine.createParticle(options, x, y, z, 0, 0, 0);
        if (particle != null) particle.setLifetime(life);
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(rgb, size);
    }

    private static void ring(Minecraft mc, double x, double y, double z, double r, int points, int rgb, float size) {
        for (int i = 0; i < points; i++) {
            double w = i * Math.PI * 2 / points;
            dot(mc, dust(rgb, size), x + Math.cos(w) * r, y, z + Math.sin(w) * r, 3);
        }
    }

    private static void draw(Minecraft mc, Player p, int[] look) {
        Vec3 pos = p.position();
        double x = pos.x;
        double y = pos.y;
        double z = pos.z;
        double head = y + (p.isCrouching() ? 1.55 : 1.85);
        double rad = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(rad); // nach vorne
        double fz = Math.cos(rad);
        double rx = Math.cos(rad);  // zur Seite
        double rz = Math.sin(rad);
        int color = RGB[look[4]];
        if (p.isFallFlying() || p.isSwimming() || p.isSleeping()) return;

        switch (look[0]) {
            case 1 -> ring(mc, x, head + 0.3, z, 0.3, 18, 0xFFE35A, 0.55F);
            case 2 -> { // Weihnachtsmuetze
                ring(mc, x, head, z, 0.3, 16, 0xFFFFFF, 0.8F);
                ring(mc, x, head + 0.14, z, 0.23, 12, 0xD7202C, 0.9F);
                ring(mc, x - fx * 0.05, head + 0.28, z - fz * 0.05, 0.15, 8, 0xD7202C, 0.9F);
                ring(mc, x - fx * 0.12, head + 0.4, z - fz * 0.12, 0.07, 5, 0xD7202C, 0.9F);
                dot(mc, dust(0xFFFFFF, 1.1F), x - fx * 0.22, head + 0.46, z - fz * 0.22, 3);
            }
            case 3 -> { // Krone
                ring(mc, x, head + 0.04, z, 0.29, 18, 0xFFC928, 0.7F);
                for (int i = 0; i < 6; i++) {
                    double w = i * Math.PI / 3;
                    for (int k = 1; k <= 2; k++) {
                        dot(mc, dust(k == 2 ? color : 0xFFC928, 0.6F), x + Math.cos(w) * 0.29, head + 0.04 + k * 0.09,
                            z + Math.sin(w) * 0.29, 3);
                    }
                }
            }
            case 4 -> { // Hoerner
                for (int s = -1; s <= 1; s += 2) {
                    for (int k = 0; k < 4; k++) {
                        double out = 0.2 + k * 0.035 + (k == 3 ? -0.02 : 0);
                        dot(mc, dust(0xC01818, 0.9F - k * 0.13F), x + rx * s * out, head + k * 0.08, z + rz * s * out, 3);
                    }
                }
            }
            default -> { }
        }

        if (look[1] > 0 && ticks % 2 == 0) {
            int rgb = look[1] == 1 ? 0xFFFFFF : look[1] == 2 ? 0x8A0F14 : look[1] == 3 ? 0x9FE4FF : color;
            double flap = 0.25 + Math.sin(ticks * 0.18) * 0.12;
            double base = y + (p.isCrouching() ? 0.85 : 1.05);
            for (int row = 0; row < WING.length; row++) {
                for (int col = 0; col < WING[row].length(); col++) {
                    if (WING[row].charAt(col) != 'X') continue;
                    for (int s = -1; s <= 1; s += 2) {
                        double out = 0.08 + col * 0.095;
                        double back = 0.22 + out * flap;
                        dot(mc, dust(rgb, 0.55F), x + rx * s * out - fx * back, base + (3 - row) * 0.11 + col * 0.02,
                            z + rz * s * out - fz * back, 3);
                    }
                }
            }
        }

        switch (look[3]) {
            case 1 -> {
                if (ticks % 2 == 0) dot(mc, ParticleTypes.SNOWFLAKE, x + rand(0.7), y + 1.6 + rand(0.6), z + rand(0.7), 20);
            }
            case 2 -> {
                if (ticks % 8 == 0) dot(mc, ParticleTypes.HEART, x + rand(0.6), y + 1.4 + rand(0.6), z + rand(0.6), 14);
            }
            case 3 -> {
                if (ticks % 3 == 0) dot(mc, ParticleTypes.END_ROD, x + rand(0.8), y + 1 + rand(1.0), z + rand(0.8), 18);
            }
            case 4 -> {
                for (int i = 0; i < 3; i++) {
                    double w = ticks * 0.25 + i * Math.PI * 2 / 3;
                    dot(mc, dust(color, 1.0F), x + Math.cos(w) * 0.75, y + 0.15, z + Math.sin(w) * 0.75, 10);
                }
            }
            default -> { }
        }
    }

    private static double rand(double range) {
        return (Math.random() * 2 - 1) * range;
    }
}
