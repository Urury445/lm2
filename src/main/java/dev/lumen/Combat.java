package dev.lumen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.concurrent.ThreadLocalRandom;

public final class Combat {
    private static final double RAD2DEG = 57.29577951308232;
    private static final List<LivingEntity> BUF = new ArrayList<>(16);
    private static int delay = 0;

    private Combat() {}

    public static void tick(Minecraft mc) {
        LumenConfig c = LumenConfig.get();
        if (!c.enabled) return;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || Compat.hasScreen(mc)) return;
        if (!p.isAlive() || p.isSpectator()) return;

        boolean ready = delay <= 0 && p.getAttackStrengthScale(0.0f) >= c.cooldown;
        if (delay > 0) delay--;
        if (!ready && !c.rotate) return;

        LivingEntity best = collect(mc, p, c);
        if (best == null) return;

        if (c.rotate) rotate(p, best, c);
        if (!ready) return;

        int hits = 0;
        if (c.maxTargets <= 1) {
            mc.gameMode.attack(p, best);
            hits = 1;
        } else {
            sort(p, c);
            for (int i = 0, n = BUF.size(); i < n && hits < c.maxTargets; i++, hits++) {
                mc.gameMode.attack(p, BUF.get(i));
            }
        }
        if (hits > 0) {
            Compat.swing(p);
            delay = c.randomDelay > 0 ? ThreadLocalRandom.current().nextInt(c.randomDelay + 1) : 0;
        }
        BUF.clear();
    }

    private static LivingEntity collect(Minecraft mc, LocalPlayer p, LumenConfig c) {
        BUF.clear();
        final Vec3 eye = p.getEyePosition();
        final double rangeSq = c.range * c.range;
        final double halfFov = c.fov / 2.0;
        final boolean fovLimited = c.fov < 360;

        AABB area = p.getBoundingBox().inflate(c.range + 1.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (e == p || !e.isAlive() || e.getHealth() <= 0) continue;
            if (e.isInvisible() && !c.invisible) continue;
            if (!typeAllowed(e, c)) continue;
            if (e instanceof Player pl && (pl.isSpectator() || c.isFriend(pl.getGameProfile().name()))) continue;
            if (e.getBoundingBox().distanceToSqr(eye) > rangeSq) continue;
            if (fovLimited && Math.abs(yawDiff(eye, p, e)) > halfFov) continue;
            if (!c.throughWalls && !p.hasLineOfSight(e)) continue;

            BUF.add(e);
            double s = score(p, eye, e, c);
            if (s < bestScore) { bestScore = s; best = e; }
        }
        return best;
    }

    private static boolean typeAllowed(LivingEntity e, LumenConfig c) {
        return (c.players && e instanceof Player)
                || (c.hostiles && e instanceof Monster)
                || (c.animals && e instanceof Animal);
    }

    private static double score(LocalPlayer p, Vec3 eye, LivingEntity e, LumenConfig c) {
        return switch (c.priority) {
            case DISTANCE -> e.getBoundingBox().distanceToSqr(eye);
            case HEALTH -> e.getHealth();
            case ANGLE -> Math.abs(yawDiff(eye, p, e));
        };
    }

    private static void sort(LocalPlayer p, LumenConfig c) {
        final Vec3 eye = p.getEyePosition();
        BUF.sort((a, b) -> Double.compare(score(p, eye, a, c), score(p, eye, b, c)));
    }

    private static float yawDiff(Vec3 eye, LocalPlayer p, LivingEntity e) {
        double dx = e.getX() - eye.x, dz = e.getZ() - eye.z;
        float yaw = (float) (Mth.atan2(dz, dx) * RAD2DEG) - 90f;
        return Mth.wrapDegrees(yaw - p.getYRot());
    }

    private static void rotate(LocalPlayer p, LivingEntity t, LumenConfig c) {
        Vec3 eye = p.getEyePosition();
        AABB box = t.getBoundingBox();
        double ty = Mth.clamp(eye.y, box.minY + 0.1, box.maxY - 0.1);
        double dx = t.getX() - eye.x, dz = t.getZ() - eye.z, dy = ty - eye.y;
        float yaw = (float) (Mth.atan2(dz, dx) * RAD2DEG) - 90f;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * RAD2DEG);

        float dYaw = Mth.wrapDegrees(yaw - p.getYRot());
        float dPitch = pitch - p.getXRot();
        if (c.jitter) {
            RandomGenerator r = ThreadLocalRandom.current();
            dYaw += (r.nextFloat() - 0.5f) * 1.2f;
            dPitch += (r.nextFloat() - 0.5f) * 0.8f;
        }
        float max = c.rotSpeed;
        p.setYRot(p.getYRot() + Mth.clamp(dYaw, -max, max));
        p.setXRot(Mth.clamp(p.getXRot() + Mth.clamp(dPitch, -max, max), -90f, 90f));
    }
}
