package cartigo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class KillEffects {
    public static final String[] NAMES = {"Aus", "Blitz", "Schockwelle", "Schnee-Explosion", "Herzen",
        "Seelen-Wirbel", "Feuerwerk"};
    private static final Map<UUID, Long> ENGAGED = new HashMap<>(); // wen ich gerade bekaempfe
    private static final Map<UUID, Long> DONE = new HashMap<>();
    private static final List<Running> RUNNING = new ArrayList<>();
    private static int nextId = -1_500_000;

    private static final class Running {
        final int type;
        final Vec3 pos;
        int age;

        Running(int type, Vec3 pos) {
            this.type = type;
            this.pos = pos;
        }
    }

    private KillEffects() {}

    public static void engage(Entity target) {
        if (!(target instanceof LivingEntity) || target == Minecraft.getInstance().player) return;
        if (target instanceof Player || Extra.get("killMobs", 2) == 1) {
            ENGAGED.put(target.getUUID(), System.currentTimeMillis());
        }
    }

    // Crystal oder Anchor: alle Spieler in der Naehe zaehlen als angegriffen
    public static void engageNear(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (Player p : mc.level.players()) {
            if (p != mc.player && p.distanceToSqr(x, y, z) < 100) engage(p);
        }
    }

    public static void death(Entity entity) {
        long now = System.currentTimeMillis();
        Long hit = ENGAGED.get(entity.getUUID());
        if (hit == null || now - hit > 10_000) return;
        Long done = DONE.get(entity.getUUID());
        if (done != null && now - done < 5_000) return;
        DONE.put(entity.getUUID(), now);
        ENGAGED.remove(entity.getUUID());
        play(entity.position());
    }

    public static void play(Vec3 pos) {
        int type = Extra.get("killFx", NAMES.length);
        if (type > 0) RUNNING.add(new Running(type, pos));
    }

    public static void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 look = mc.player.getLookAngle();
        play(mc.player.position().add(look.x * 5, 0, look.z * 5));
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            RUNNING.clear();
            ENGAGED.clear();
            return;
        }
        // manche Server schicken keine Todesmeldung: dann zaehlt 0 Leben
        List<Entity> dead = new ArrayList<>();
        for (Player p : level.players()) {
            if (ENGAGED.containsKey(p.getUUID()) && p.isDeadOrDying()) dead.add(p);
        }
        dead.forEach(KillEffects::death);
        for (int i = RUNNING.size() - 1; i >= 0; i--) {
            Running r = RUNNING.get(i);
            step(level, r);
            if (++r.age > 24) RUNNING.remove(i);
        }
    }

    private static void step(ClientLevel level, Running r) {
        double x = r.pos.x;
        double y = r.pos.y;
        double z = r.pos.z;
        int a = r.age;
        switch (r.type) {
            case 1 -> { // Blitz (nur Optik)
                if (a == 0 || a == 8) {
                    LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
                    bolt.setVisualOnly(true);
                    bolt.setPos(x, y, z);
                    bolt.setId(nextId--);
                    level.addEntity(bolt);
                }
            }
            case 2 -> { // Schockwelle
                if (a == 0) sound(level, r.pos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.7F);
                if (a > 14) return;
                double radius = 0.6 + a * 0.55;
                for (int i = 0; i < 56; i++) {
                    double w = i * Math.PI * 2 / 56;
                    level.addParticle(new DustParticleOptions(a % 2 == 0 ? 0x66CCFF : 0xFFFFFF, 1.6F),
                        x + Math.cos(w) * radius, y + 0.25, z + Math.sin(w) * radius, 0, 0, 0);
                    if (i % 4 == 0) level.addParticle(ParticleTypes.CLOUD, x + Math.cos(w) * radius, y + 0.1,
                        z + Math.sin(w) * radius, Math.cos(w) * 0.1, 0.01, Math.sin(w) * 0.1);
                }
            }
            case 3 -> { // Schnee-Explosion
                if (a == 0) {
                    sound(level, r.pos, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
                    for (int i = 0; i < 160; i++) {
                        level.addParticle(ParticleTypes.SNOWFLAKE, x, y + 1, z, rand(0.35), rand(0.35), rand(0.35));
                    }
                }
                for (int i = 0; i < 6; i++) {
                    level.addParticle(new DustParticleOptions(0xDDF4FF, 1.2F), x + rand(1.5), y + 1 + rand(1.2),
                        z + rand(1.5), 0, 0, 0);
                }
            }
            case 4 -> { // Herzen
                if (a == 0) sound(level, r.pos, SoundEvents.PLAYER_LEVELUP, 1.6F);
                for (int i = 0; i < 3; i++) {
                    level.addParticle(ParticleTypes.HEART, x + rand(0.9), y + a * 0.1 + rand(0.3), z + rand(0.9), 0, 0, 0);
                }
            }
            case 5 -> { // Seelen-Wirbel
                if (a == 0) sound(level, r.pos, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F);
                for (int i = 0; i < 6; i++) {
                    double w = a * 0.6 + i * Math.PI / 3;
                    double radius = 1.3 - a * 0.04;
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(w) * radius, y + a * 0.14,
                        z + Math.sin(w) * radius, 0, 0.02, 0);
                }
                if (a % 4 == 0) level.addParticle(ParticleTypes.SOUL, x, y + 0.5, z, 0, 0.08, 0);
            }
            default -> { // Feuerwerk
                if (a == 0 || a == 7 || a == 14) {
                    double cy = y + 2 + a * 0.1;
                    int color = a == 0 ? 0xFF4040 : a == 7 ? 0x40A0FF : 0xFFD040;
                    sound(level, r.pos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F + a * 0.02F);
                    for (int i = 0; i < 90; i++) {
                        double dy = 1 - 2 * (i + 0.5) / 90;
                        double ring = Math.sqrt(1 - dy * dy);
                        double w = i * 2.39996;
                        for (int k = 1; k <= 2; k++) {
                            level.addParticle(new DustParticleOptions(color, 1.4F), x + Math.cos(w) * ring * k,
                                cy + dy * k, z + Math.sin(w) * ring * k, 0, 0, 0);
                        }
                        level.addParticle(ParticleTypes.FIREWORK, x, cy, z, Math.cos(w) * ring * 0.25, dy * 0.25,
                            Math.sin(w) * ring * 0.25);
                    }
                }
            }
        }
    }

    private static double rand(double range) {
        return (Math.random() * 2 - 1) * range;
    }

    private static void sound(ClientLevel level, Vec3 p, net.minecraft.sounds.SoundEvent sound, float pitch) {
        level.playLocalSound(p.x, p.y, p.z, sound, SoundSource.PLAYERS, 1.0F, pitch, false);
    }
}
