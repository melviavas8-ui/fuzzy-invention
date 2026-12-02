package klodovka.daamky.client.feature.impl.combat.aura.rotation;

import java.security.SecureRandom;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.feature.TaskHandler;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.feature.impl.combat.aura.AttackTimer;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.LegacyRotation.Ctx;
import klodovka.daamky.client.feature.impl.combat.aura.rotation.LegacyRotation.Strategy;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.math.Rotation;

/** Daamky 1.1 aura rotations ported to the 26.3 base. Mode id -> handler. */
public final class LegacyRotations implements IMinecraft {
    private static final SecureRandom RNG = new SecureRandom();

    /** Mode ids added to AttackAura (appended after the base modes, no id collides with them). */
    public static final String[] MODES = {
        "snap", "legitsnap", "spookytime", "spookytime2", "spookytime3",
        "whiterise", "sloth", "reallyworld", "mlsac"
    };

    private LegacyRotations() {}

    public static void register(Map<String, TaskHandler> map, AttackAura aura) {
        map.put("snap", new LegacyRotation(aura, new Snap(50.0F, 50.0F)));
        map.put("legitsnap", new LegacyRotation(aura, new Snap(55.0F, 0.0F)));
        map.put("spookytime", new LegacyRotation(aura, new SpookyTime()));
        map.put("spookytime2", new LegacyRotation(aura, new SpookyTime2()));
        map.put("spookytime3", new LegacyRotation(aura, new SpookyTime3()));
        map.put("whiterise", new LegacyRotation(aura, new WhiteRise()));
        map.put("sloth", new LegacyRotation(aura, new Sloth()));
        map.put("reallyworld", new LegacyRotation(aura, new ReallyWorld()));
        map.put("mlsac", new LegacyRotation(aura, new Mlsac()));
    }

    // ---- helpers ----
    private static float lerpRnd(float a, float b) { return Mth.lerp(RNG.nextFloat(), a, b); }

    private static float easeOutBack(float t) {
        float c1 = 1.70158F, c3 = c1 + 1.0F, f = t - 1.0F;
        return 1.0F + c3 * f * f * f + c1 * f * f;
    }

    /** Straight-line step: yaw/pitch move proportionally, each capped by speed. */
    private static Rotation line(Rotation cur, Rotation to, float speed) {
        float yd = Mth.wrapDegrees(to.getYaw() - cur.getYaw());
        float pd = to.getPitch() - cur.getPitch();
        float diff = Math.max((float)Math.hypot(Math.abs(yd), Math.abs(pd)), 1.0E-4F);
        float sy = Math.abs(yd / diff) * speed, sp = Math.abs(pd / diff) * speed;
        return new Rotation(cur.getYaw() + Mth.clamp(yd, -sy, sy), cur.getPitch() + Mth.clamp(pd, -sp, sp));
    }

    /** Shared "animate to target with easeOutBack" used by ReallyWorld / MLSAC / SpookyTime2. */
    private static final class Anim {
        float progress = 1.0F, startYaw, startPitch, endYaw, endPitch;
        Rotation step(Rotation from, float ty, float tp, float speed) {
            if (progress >= 1.0F || Math.abs(Mth.wrapDegrees(ty - endYaw)) > 6.0F || Math.abs(tp - endPitch) > 6.0F) {
                startYaw = from.getYaw(); startPitch = from.getPitch(); endYaw = ty; endPitch = tp; progress = 0.0F;
            }
            progress = Mth.clamp(progress + speed, 0.0F, 1.0F);
            float e = easeOutBack(progress);
            return new Rotation(startYaw + Mth.wrapDegrees(endYaw - startYaw) * e,
                Mth.clamp(startPitch + (endPitch - startPitch) * e, -89.0F, 89.0F));
        }
        void reset() { progress = 1.0F; }
    }

    // ---- Snap / LegitSnap: snap onto the target when an attack is about to happen, otherwise return to the camera ----
    private record Snap(float speed, float holdMs) implements Strategy {
        @Override public Rotation step(Ctx c) {
            if (c.canAttackIn(1)) return line(c.current(), c.goal(), speed * 1.5F);
            Rotation view = new Rotation(mc.player.getYRot(), mc.player.getXRot());
            float s = holdMs > 0.0F && !AttackTimer.hasElapsed((long)holdMs) ? 0.0F : speed / 1.5F;
            return line(c.current(), view, s);
        }
    }

    // ---- SpookyTime ----
    private static final class SpookyTime implements Strategy {
        @Override public Rotation step(Ctx c) {
            float yd = c.yawDelta(), pd = c.pitchDelta();
            if (Math.hypot(yd, pd) < 1.0E-4) return c.current();
            boolean boosted = (c.aura().getAttackCount() % 8) != 3;
            float yw = boosted ? lerpRnd(0.6F, 0.8F) : lerpRnd(0.3F, 0.4F);
            float pw = boosted ? lerpRnd(0.6F, 0.8F) : lerpRnd(0.3F, 0.4F);
            float interp = Mth.lerp(RNG.nextFloat(), lerpRnd(50.0F, 55.0F), 0.1F);
            float t = Mth.clamp(mc.player.getAttackStrengthScale(0.0F), 0.0F, 1.0F);
            float ease = t < 0.5F ? 8.0F * t * t * t * t : 1.0F - 8.0F * (t - 1.0F) * (t - 1.0F) * (t - 1.0F) * (t - 1.0F);
            float yStep = yw * interp * 0.1F * (boosted ? 0.5F : 1.0F);
            float pStep = pw * lerpRnd(0.05F, 0.5F) * 0.1F;
            float scale = 0.1F + 0.5F * ease;
            return new Rotation(c.current().getYaw() + (yd + lerpRnd(-0.14F, 0.14F)) * yStep * scale,
                Mth.clamp(c.current().getPitch() + (pd + lerpRnd(-0.14F, 0.14F)) * pStep * scale, -89.0F, 90.0F));
        }
    }

    // ---- SpookyTime2 ----
    private static final class SpookyTime2 implements Strategy {
        private final Anim anim = new Anim();
        @Override public void reset() { anim.reset(); }
        @Override public Rotation step(Ctx c) {
            Rotation cur = c.current();
            float yd = c.yawDelta(), pd = c.pitchDelta();
            float len = Math.max((float)Math.hypot(Math.abs(yd), Math.abs(pd)), 1.0E-4F);
            float ySpeed = lerpRnd(25.0F, 360.0F), pSpeed = lerpRnd(4.0F, 10.0F);
            double time = System.currentTimeMillis() / 70.0;
            float oy = (float)(5.0 * Math.cos(time)), op = (float)(4.0 * Math.sin(time));
            if ((Math.abs(yd) < 2.0F && Math.abs(pd) < 2.0F) || RNG.nextInt(8) == 0) { ySpeed = pSpeed = 0.0F; oy = op = 0.0F; }
            float ys = Math.abs(yd / len) * ySpeed, ps = Math.abs(pd / len) * pSpeed;
            float ny = cur.getYaw() + Mth.clamp(yd, -ys, ys);
            float np = Mth.clamp(cur.getPitch() + Mth.clamp(pd, -ps, ps), -89.0F, 89.0F);
            return anim.step(cur, ny + oy, np + op, lerpRnd(0.1F, 0.4F));
        }
    }

    // ---- SpookyTime3 ----
    private static final class SpookyTime3 implements Strategy {
        private long lastRandomAt;
        private float smY, smP, rndY, rndP;
        private int lastTick = Integer.MIN_VALUE;
        @Override public void reset() { lastTick = Integer.MIN_VALUE; lastRandomAt = 0L; smY = smP = rndY = rndP = 0.0F; }
        @Override public Rotation step(Ctx c) {
            int tick = mc.player.tickCount;
            if (lastTick == tick) return c.current();
            lastTick = tick;
            Vec3 eye = c.eye();
            AABB box = c.target().getBoundingBox();
            if (box.contains(eye)) return c.current();
            double range = mc.player.distanceTo(c.target());
            float cy = c.current().getYaw(), cp = c.current().getPitch();
            float yd = c.yawDelta(), pd = Mth.wrapDegrees(c.pitchDelta());
            boolean hit = LegacyRotation.rayHits(eye, box, cy, cp, range);
            float yStep = Math.min(Math.abs(yd), hit ? 40.2F : 50.2F);
            float pStep = Math.min(Math.abs(pd), hit ? 0.2F : 16.2F);
            float ny = cy + (yd > 0 ? yStep : -yStep) * 0.977F;
            float np = cp + (pd > 0 ? pStep : -pStep) * 0.977F;
            long now = System.currentTimeMillis();
            if (now - lastRandomAt > 30L) {
                lastRandomAt = now;
                rndY = (float)(RNG.nextDouble() * 15.0 - 7.5);
                rndP = (float)(RNG.nextDouble() * 4.0 - 2.0);
            }
            smY += (rndY - smY) * 0.7F;
            smP += (rndP - smP) * 0.7F;
            ny += smY;
            np = Mth.clamp(np + smP, -90.0F, 90.0F);
            if (hit && !LegacyRotation.rayHits(eye, box, ny, np, range)) {
                for (float k = 0.5F; k >= 0.0625F; k *= 0.5F) {
                    float ty = cy + (ny - cy) * k, tp = cp + (np - cp) * k;
                    if (LegacyRotation.rayHits(eye, box, ty, tp, range)) return new Rotation(ty, tp);
                }
                return new Rotation(cy, cp);
            }
            return new Rotation(ny, np);
        }
    }

    // ---- WhiteRise ----
    private static final class WhiteRise implements Strategy {
        private final Random random = new Random();
        private int targetId = Integer.MIN_VALUE, tick;
        private Object world;
        private float yaw, pitch, phase, noise;
        private boolean reversing;
        @Override public void reset() { targetId = Integer.MIN_VALUE; world = null; }
        @Override public Rotation step(Ctx c) {
            if (targetId != c.target().getId() || world != mc.level) {
                targetId = c.target().getId(); world = mc.level;
                yaw = c.current().getYaw(); pitch = c.current().getPitch();
                phase = 0.0F; noise = 0.0F; reversing = false; tick = 0;
            }
            if (mc.player.isBlocking()) {
                yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
                return new Rotation(yaw, pitch);
            }
            tick++;
            noise = (float)((Math.sin(tick * 0.17) * 0.12 + (random.nextDouble() * 0.08 - 0.04)) * 0.7);
            float yawDiff = Math.abs(Mth.wrapDegrees(c.goal().getYaw() - yaw));
            boolean ready = mc.player.getAttackStrengthScale(1.0F) > 0.9F;
            boolean fly = mc.player.isFallFlying();
            if (!reversing) {
                float inc = 0.0055F + (yawDiff > 60.0F ? 0.0288F : yawDiff > 30.0F ? 0.0144F : 0.0072F);
                if (ready) inc += 0.012857143F;
                phase += inc * (1.6F + noise);
                if (phase >= 0.22F) reversing = true;
            } else {
                phase -= (ready ? 0.045F : 0.008F) * (2.1F + noise);
                if (phase <= -0.04F) reversing = false;
            }
            float strength = Mth.clamp(phase, 0.0F, fly ? 0.38F : 0.26F);
            if (ready) strength = Math.min(strength + 0.1F, fly ? 0.46F : 0.34F);
            strength += noise * 0.5F;
            if (tick % 7 == 0) strength += 0.03F;
            float yLim = fly ? 42.0F : (ready ? 28.0F : 20.0F), pLim = fly ? 12.0F : (ready ? 4.5F : 2.8F);
            float yd = Mth.clamp(Mth.wrapDegrees(c.goal().getYaw() - yaw), -yLim, yLim);
            float pd = Mth.clamp(c.goal().getPitch() - pitch, -pLim, pLim);
            float ny = yaw + yd * strength * (0.85F + noise * 0.4F);
            float np = pitch + pd * strength * 0.28F;
            yaw = Mth.wrapDegrees(ny); pitch = Mth.clamp(np, -89.0F, 89.0F);
            return new Rotation(yaw, pitch);
        }
    }

    // ---- Sloth (old "Byram") ----
    private static final class Sloth implements Strategy {
        @Override public Rotation step(Ctx c) {
            float jt = 64.0F * (float)Math.cos(System.currentTimeMillis() / 29.0);
            float jt2 = 12.0F * (float)Math.cos(System.currentTimeMillis() / 29.0);
            if (c.canAttackIn(1)) { jt = 0.0F; jt2 = 0.0F; }
            return new Rotation(c.current().getYaw() + Mth.clamp(c.yawDelta(), -70.0F, 70.0F) + jt,
                Mth.clamp(c.current().getPitch() + Mth.clamp(c.pitchDelta(), -15.0F, 15.0F), -90.0F, 90.0F) + jt2);
        }
    }

    // ---- ReallyWorld ----
    private static final class ReallyWorld implements Strategy {
        private final Anim anim = new Anim();
        @Override public void reset() { anim.reset(); }
        @Override public Rotation step(Ctx c) {
            float jy = (float)Math.cos(System.currentTimeMillis() / 21.0), jp = (float)Math.sin(System.currentTimeMillis() / 21.0);
            // old code clamped by 360 deg/step, i.e. jumped straight to the target; the easing is what makes it smooth
            float ty = c.current().getYaw() + c.yawDelta(), tp = Mth.clamp(c.goal().getPitch(), -89.0F, 89.0F);
            return anim.step(c.current(), ty + jy, tp + jp, lerpRnd(15.0F, 16.0F));
        }
    }

    // ---- MLSAC ----
    private static final class Mlsac implements Strategy {
        private final Anim anim = new Anim();
        @Override public void reset() { anim.reset(); }
        @Override public Rotation step(Ctx c) {
            float yd = c.yawDelta(), pd = c.pitchDelta();
            float diff = Math.max((float)Math.hypot(Math.abs(yd), Math.abs(pd)), 1.0E-4F);
            float jy = (float)(lerpRnd(5.0F, 35.0F) * Math.cos(System.currentTimeMillis() / 90.0));
            float jp = (float)(lerpRnd(5.0F, 15.0F) * Math.sin(System.currentTimeMillis() / 90.0));
            float sy = Math.abs(yd / diff) * 180.0F, sp = Math.abs(pd / diff) * 5.0F;
            float fy = c.current().getYaw() + Mth.clamp(yd, -sy, sy);
            float fp = Mth.clamp(c.current().getPitch() + Mth.clamp(pd, -sp, sp), -89.0F, 89.0F);
            return anim.step(c.current(), fy + jy, fp + jp, lerpRnd(0.1F, 0.4F));
        }
    }
}
