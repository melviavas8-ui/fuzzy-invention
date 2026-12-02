package klodovka.daamky.client.feature.impl.visual.killeffect;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.render.world.Render3DUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * World-space kill/totem effects from Daamky 1.1: Thunder (kill) and the golden Cross (totem).
 * The math is the old one; drawing uses the base's batches: world-space gradient lines and glow boxes.
 */
public final class KillFx {
    public enum Kind {
        THUNDER(1100L), T_CROSS(2300L);

        final long baseMs;

        Kind(long baseMs) {
            this.baseMs = baseMs;
        }
    }

    private static final int MAX_ACTIVE = 8;
    private static final float TAU = (float) (Math.PI * 2.0);
    /** Old line widths were tuned for another renderer; this maps them to the base's line width. */
    private static final float WIDTH_SCALE = 0.4F;

    private final List<Fx> active = new ArrayList<>();
    private int seedCounter = 1;

    // Per-frame drawing state.
    private double ox, oy, oz;
    private float sc = 1.0F;
    private Vec3 cam = Vec3.ZERO;
    private PoseStack pose;
    private Render3DUtil.LineBatch glowLines;
    private Render3DUtil.LineBatch coreLines;
    private Render3DUtil.BoxBatch glowBoxes;

    public void spawn(Kind kind, Vec3 pos, float height, int color, float speed, float scale) {
        if (kind == null || pos == null) return;
        while (this.active.size() >= MAX_ACTIVE) this.active.remove(0);
        long duration = Math.max(300L, (long) (kind.baseMs / Mth.clamp(speed, 0.25F, 2.0F)));
        this.active.add(new Fx(kind, pos.x, pos.y, pos.z, Math.max(height, 0.6F), color | 0xFF000000,
            System.currentTimeMillis(), duration, this.seedCounter++ * 7919, scale));
    }

    public void clear() {
        this.active.clear();
    }

    public void render(Render3DEvent event) {
        if (this.active.isEmpty()) return;
        this.pose = event.getMatrices();
        this.cam = event.getCamera().position();
        float camYaw = (float) Math.toRadians(event.getCamera().yRot());
        long now = System.currentTimeMillis();

        try (Render3DUtil.LineBatch glowLineBatch = Render3DUtil.glowLineBatch();
             Render3DUtil.LineBatch lineBatch = Render3DUtil.lineBatch();
             Render3DUtil.BoxBatch boxBatch = Render3DUtil.glowBoxBatch()) {
            this.glowLines = glowLineBatch;
            this.coreLines = lineBatch;
            this.glowBoxes = boxBatch;

            Iterator<Fx> it = this.active.iterator();
            while (it.hasNext()) {
                Fx f = it.next();
                long elapsed = now - f.start;
                if (elapsed >= f.dur) {
                    it.remove();
                    continue;
                }
                float u = (float) elapsed / (float) f.dur;
                float t = (float) elapsed / 1000.0F * ((float) f.kind.baseMs / (float) f.dur);
                boolean body = f.kind == Kind.T_CROSS;
                this.ox = f.x;
                this.oy = body ? f.y + f.h * 0.6 : f.y;
                this.oz = f.z;
                this.sc = body ? 1.0F + (f.sc - 1.0F) * 0.6F : f.sc;
                switch (f.kind) {
                    case THUNDER -> this.thunder(f, u, t);
                    case T_CROSS -> this.cross(f, u, t, camYaw);
                }
            }
            glowLineBatch.draw();
            lineBatch.draw();
            boxBatch.draw();
        }
        this.glowLines = null;
        this.coreLines = null;
        this.glowBoxes = null;
    }

    // ------------------------------------------------------------- Thunder

    private void thunder(Fx f, float u, float t) {
        float fl = u < 0.1F ? 1.0F : u < 0.18F ? 0.25F : u < 0.28F ? 1.0F : Math.max(0.0F, 1.0F - (u - 0.28F) / 0.72F);
        int light = mix(f.color, 0xFFFFFFFF, 0.7F);
        int n = 14;
        Vec3 prev = null;
        Vec3[] branches = new Vec3[3];
        int nb = 0;
        for (int k = 0; k <= n; k++) {
            float s = k / (float) n;
            float amp = (1.0F - s) * 3.2F;
            Vec3 p = new Vec3(f.x + (rnd(f.seed, k, 0) - 0.5F) * amp, f.y + 42.0F * (1.0F - s), f.z + (rnd(f.seed, k, 1) - 0.5F) * amp);
            if (k == 4 || k == 7 || k == 10) branches[nb++] = p;
            if (prev != null) {
                this.line(prev, p, withAlpha(f.color, (int) (110 * fl)), 16.0F);
                this.line(prev, p, withAlpha(light, (int) (255 * fl)), 5.5F);
                this.glow(p.x, p.y, p.z, 0.55F, f.color, 0.45F * fl);
            }
            prev = p;
        }
        for (int bi = 0; bi < nb; bi++) {
            Vec3 b = branches[bi];
            float dirx = rnd(f.seed, bi, 8) - 0.5F;
            float dirz = rnd(f.seed, bi, 9) - 0.5F;
            for (int k = 0; k < 6; k++) {
                Vec3 next = b.add(dirx * 3.2F + (rnd(f.seed, k + bi * 7, 2) - 0.5F) * 1.6F, -2.6F,
                    dirz * 3.2F + (rnd(f.seed, k + bi * 7, 3) - 0.5F) * 1.6F);
                this.line(b, next, withAlpha(light, (int) (210 * fl)), 3.0F);
                b = next;
            }
        }
        this.glow(f.x, f.y + 0.3, f.z, 3.2F * fl + 0.2F, f.color, 0.85F * fl);
        this.glow(f.x, f.y + 0.3, f.z, 0.7F * fl + 0.1F, light, 0.9F * fl);
        if (u < 0.5F) {
            this.ring(f.x, f.y + 0.05, f.z, 4.5F * easeOut(u * 2.0F), 36, light, (int) (220 * (1.0F - u * 2.0F)), 2.4F);
        }
        for (int i = 0; i < 18; i++) {
            float a = rnd(f.seed, i, 4) * TAU;
            float spd = 1.0F + rnd(f.seed, i, 5) * 2.5F;
            float d = 1.0F - (float) Math.exp(-3.0F * t);
            this.glow(f.x + Math.cos(a) * spd * d, f.y + 0.2 + (1.5F + rnd(f.seed, i, 6) * 2.0F) * t - 5.0F * t * t,
                f.z + Math.sin(a) * spd * d, 0.07F, light, fl);
        }
    }

    // --------------------------------------------------------- Totem cross

    private void cross(Fx f, float u, float t, float camYaw) {
        float swing = (float) Math.sin(t * 2.2F) * 0.5F;
        double hx = Math.cos(camYaw + swing);
        double hz = Math.sin(camYaw + swing);
        float env = env(u, 0.12F, 0.35F);
        float s = 0.2F + 0.8F * easeOut(Math.min(1.0F, u / 0.3F));
        double cx = f.x;
        double cy = f.y + f.h * 0.6 + 2.8F * easeOut(Math.min(1.0F, u / 0.75F));
        double cz = f.z;
        int gold = f.color;
        int light = mix(f.color, 0xFFFFFFFF, 0.65F);
        Vec3 v0 = new Vec3(cx, cy - 0.95F * s, cz);
        Vec3 v1 = new Vec3(cx, cy + 0.95F * s, cz);
        double hy = cy + 0.35F * s;
        Vec3 h0 = new Vec3(cx - hx * 0.55F * s, hy, cz - hz * 0.55F * s);
        Vec3 h1 = new Vec3(cx + hx * 0.55F * s, hy, cz + hz * 0.55F * s);
        this.line(v0, v1, withAlpha(gold, (int) (120 * env)), 10.0F);
        this.line(h0, h1, withAlpha(gold, (int) (120 * env)), 10.0F);
        this.line(v0, v1, withAlpha(light, (int) (255 * env)), 3.5F);
        this.line(h0, h1, withAlpha(light, (int) (255 * env)), 3.5F);
        for (int i = 0; i < 9; i++) {
            this.glow(cx, cy - 0.95F * s + i * 0.2375F * s, cz, 0.2F * s, gold, 0.5F * env);
        }
        for (int i = 0; i < 5; i++) {
            double o = (i - 2) * 0.275F * s;
            this.glow(cx + hx * o, hy, cz + hz * o, 0.2F * s, gold, 0.5F * env);
        }
        this.glow(cx, hy, cz, 0.95F * s, gold, 0.55F * env);
        this.glow(cx, hy, cz, 0.4F * s, light, 0.85F * env);
        for (int i = 0; i < 18; i++) {
            float a = rnd(f.seed, i, 0) * TAU + t * 1.5F;
            float r = 0.5F + 0.6F * rnd(f.seed, i, 1);
            float tw = (float) (Math.sin(t * 8.0F + rnd(f.seed, i, 2) * 6.0F) * 0.5 + 0.5);
            this.glow(cx + Math.cos(a) * r, cy + (rnd(f.seed, i, 3) - 0.5F) * 1.6F, cz + Math.sin(a) * r,
                0.05F + 0.04F * rnd(f.seed, i, 4), light, tw * env);
        }
        for (int i = 0; i < 14; i++) {
            float age = (t * 1.3F + rnd(f.seed, i, 5)) % 1.0F;
            this.glow(cx + (rnd(f.seed, i, 6) - 0.5F) * 0.5F, cy - 0.3F - age * 2.4F, cz + (rnd(f.seed, i, 7) - 0.5F) * 0.5F,
                0.06F, gold, (1.0F - age) * 0.8F * env);
        }
        if (u < 0.1F) {
            float k = 1.0F - u / 0.1F;
            this.glow(f.x, f.y + f.h * 0.6, f.z, 1.6F * k, light, 0.9F * k);
        }
    }

    // ------------------------------------------------------------- drawing

    /** A soft light point drawn as two nested glow cubes (outer halo, bright core). */
    private void glow(double x, double y, double z, float size, int color, float alpha) {
        if (alpha <= 0.01F || this.glowBoxes == null) return;
        double tx = this.ox + (x - this.ox) * this.sc;
        double ty = this.oy + (y - this.oy) * this.sc;
        double tz = this.oz + (z - this.oz) * this.sc;
        float rx = (float) (tx - this.cam.x);
        float ry = (float) (ty - this.cam.y);
        float rz = (float) (tz - this.cam.z);
        float halo = size * this.sc * 0.3F;
        this.glowBoxes.fill(this.pose, rx - halo, ry - halo, rz - halo, rx + halo, ry + halo, rz + halo,
            withAlpha(color, Math.round(255.0F * Math.min(1.0F, alpha * 0.4F))));
        float core = size * this.sc * 0.08F;
        this.glowBoxes.fill(this.pose, rx - core, ry - core, rz - core, rx + core, ry + core, rz + core,
            withAlpha(color, Math.round(255.0F * Math.min(1.0F, alpha))));
    }

    private void line(Vec3 a, Vec3 b, int color, float width) {
        if (this.glowLines == null || ((color >>> 24) & 0xFF) <= 2) return;
        Vec3 ta = new Vec3(this.ox + (a.x - this.ox) * this.sc, this.oy + (a.y - this.oy) * this.sc, this.oz + (a.z - this.oz) * this.sc);
        Vec3 tb = new Vec3(this.ox + (b.x - this.ox) * this.sc, this.oy + (b.y - this.oy) * this.sc, this.oz + (b.z - this.oz) * this.sc);
        float w = width * WIDTH_SCALE * (float) Math.sqrt(this.sc);
        // Wide, translucent strokes are the glow layer; thin bright ones are the core.
        (width >= 8.0F ? this.glowLines : this.coreLines).line(this.pose, ta, tb, color, color, w);
    }

    private void ring(double cx, double cy, double cz, float radius, int segments, int color, int alpha, float width) {
        if (alpha <= 3) return;
        int c = withAlpha(color, Math.min(255, alpha));
        double px = cx + radius;
        double pz = cz;
        for (int i = 1; i <= segments; i++) {
            float angle = i * TAU / segments;
            double nx = cx + Math.cos(angle) * radius;
            double nz = cz + Math.sin(angle) * radius;
            this.line(new Vec3(px, cy, pz), new Vec3(nx, cy, nz), c, width);
            px = nx;
            pz = nz;
        }
    }

    // ------------------------------------------------------------- helpers

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }

    private static int mix(int a, int b, float k) {
        int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * k);
        int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * k);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
        return 0xFF000000 | (Mth.clamp(r, 0, 255) << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(bl, 0, 255);
    }

    private static float rnd(int seed, int i, int k) {
        int h = seed * 374761393 + i * 668265263 + k * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
    }

    private static float easeOut(float v) {
        float c = 1.0F - clamp01(v);
        return 1.0F - c * c * c;
    }

    private static float env(float u, float in, float out) {
        return Math.min(clamp01(u / in), clamp01((1.0F - u) / out));
    }

    private record Fx(Kind kind, double x, double y, double z, float h, int color, long start, long dur, int seed, float sc) {
    }
}
