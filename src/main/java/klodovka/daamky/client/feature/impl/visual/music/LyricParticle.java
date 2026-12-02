package klodovka.daamky.client.feature.impl.visual.music;

import klodovka.daamky.client.render.GuiScale;
import klodovka.daamky.client.render.ProjectionUtil;
import klodovka.daamky.client.render.Radius;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.render.font.MsdfFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * A timestamped lyric anchored at a point in the world. The anchor is projected to the screen every frame,
 * so the line follows the world like a billboard; animations and glow math come from Daamky 1.1.
 */
public final class LyricParticle {
    private static final float VAPORIZE_START = 0.64F;
    /** Glow brightness left over at the moment the text is gone (start of the afterglow). */
    private static final float REMNANT = 0.55F;
    /** Height of one text line in blocks (old billboard: 9 font px * 0.02). */
    private static final float TEXT_BLOCKS = 0.18F;
    private static final int MAX_HALO_SEGMENTS = 24;

    private final String text;
    private final Vec3 basePosition;
    private final long spawnTimeMs;
    private final long durationMs;
    private final float floatHeight;
    private final float tiltSign;
    private final float hueSeed = (float) Math.random();

    // Animation state, recomputed every frame by computeAnim().
    private float aAlpha;
    private float aGlow;
    private float aScale;
    private float aTilt;
    private float aOffX;
    private double aOffY;

    public LyricParticle(String text, Vec3 basePosition, long spawnTimeMs, long durationMs, float floatHeight) {
        this.text = text;
        this.basePosition = basePosition;
        this.spawnTimeMs = spawnTimeMs;
        this.durationMs = Math.max(1L, durationMs);
        this.floatHeight = floatHeight;
        this.tiltSign = Math.random() > 0.5 ? 1.0F : -1.0F;
    }

    public Vec3 getBasePosition() {
        return this.basePosition;
    }

    /** True while the text is still visible (the glow may outlive it, see {@link #isDead}). */
    public boolean isTextAlive(long nowMs) {
        return nowMs - this.spawnTimeMs < this.durationMs;
    }

    public boolean isDead(long nowMs, long afterglowMs) {
        return nowMs - this.spawnTimeMs >= this.durationMs + Math.max(0L, afterglowMs);
    }

    public void render(GuiGraphicsExtractor ctx, MsdfFont font, String animation, long nowMs, LyricGlow glow) {
        long elapsed = nowMs - this.spawnTimeMs;
        long afterglow = Math.max(0L, glow.afterglowMs);
        if (elapsed < 0L || elapsed >= this.durationMs + afterglow) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null) return;

        boolean textPhase = elapsed < this.durationMs;
        float progress = textPhase ? Mth.clamp((float) elapsed / (float) this.durationMs, 0.0F, 1.0F) : 1.0F;
        this.computeAnim(animation, progress, textPhase ? elapsed : this.durationMs, afterglow);

        float glowAlpha;
        if (textPhase) {
            glowAlpha = this.aGlow;
        } else {
            // Text is gone: the halo stays at its final position, drifts up a little, widens and fades out.
            float u = Mth.clamp((float) (elapsed - this.durationMs) / (float) Math.max(1L, afterglow), 0.0F, 1.0F);
            float k = 1.0F - u;
            glowAlpha = REMNANT * k * k;
            this.aScale *= 1.0F + 0.12F * u;
            this.aOffY += 0.10 * u;
        }

        Vec3 anchor = this.basePosition.add(0.0, this.aOffY, 0.0);
        Vector2f screen = ProjectionUtil.worldToScreen(anchor);
        if (screen == null) return;

        double distance = mc.gameRenderer.mainCamera().position().distanceTo(anchor);
        float perBlock = ProjectionUtil.getPixelsPerBlock(distance)
            * GuiScale.getScaledHeightInt() / Math.max(1.0F, (float) mc.getWindow().getHeight());
        float size = Mth.clamp(TEXT_BLOCKS * perBlock * this.aScale, 5.0F, 90.0F);
        float lineHeight = font.getHeight(size);
        float width = font.getWidth(this.text, size);
        float unit = size / 9.0F;
        float startX = screen.x - width / 2.0F + this.aOffX * unit;
        float topY = screen.y - lineHeight / 2.0F;

        // Pass 1: glow behind the text.
        float pulse = glow.pulse
            ? 0.84F + 0.16F * (float) Math.sin(elapsed * 0.0035 * glow.pulseSpeed)
            : 1.0F;
        float level = glow.intensity * glowAlpha * pulse;
        if (glow.intensity > 0.01F && level > 0.01F) {
            float outer = lineHeight * 2.6F * glow.size;
            this.drawHaloRow(ctx, startX, screen.y, width, outer, outer * 0.42F, 0.13F * level, 0.0F, nowMs, glow);
            if (glow.core > 0.01F) {
                float core = lineHeight * 1.45F * (0.8F + 0.2F * glow.size);
                this.drawHaloRow(ctx, startX, screen.y, width, core, core * 0.45F, 0.30F * glow.core * level, 0.28F, nowMs, glow);
            }
        }

        // Pass 2: the crisp text itself.
        if ("Vaporize".equals(animation) && progress >= VAPORIZE_START && textPhase) {
            this.drawEvaporatingLetters(ctx, font, startX, topY, size, nowMs, progress, glow.textColor, perBlock);
            return;
        }
        if (!textPhase || this.aAlpha <= 0.001F) return;
        int color = withAlpha(glow.textColor, Math.round(255.0F * this.aAlpha));
        Matrix3x2f matrix = this.aTilt != 0.0F ? rotated(ctx, screen.x, screen.y, this.aTilt) : null;
        font.draw(ctx, this.text, startX, topY, color, size, matrix != null ? matrix : ctx.pose());
    }

    private void drawHaloRow(GuiGraphicsExtractor ctx, float startX, float centerY, float width,
                             float size, float step, float alpha, float whiten, long nowMs, LyricGlow glow) {
        int alphaByte = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        if (alphaByte <= 0) return;
        int segments = Mth.clamp((int) Math.ceil(width / Math.max(0.5F, step)), 1, MAX_HALO_SEGMENTS);
        float half = size * 0.5F;
        for (int i = 0; i <= segments; i++) {
            float t = (float) i / (float) segments;
            int rgb = this.glowRgb(t, nowMs, glow);
            if (whiten > 0.0F) rgb = lerpRgb(rgb, 0xFFFFFF, whiten);
            float cx = startX + width * t;
            new RenderUtil(ctx, cx - half, centerY - half, size, size)
                .glow(withAlpha(rgb, alphaByte), 1.0F, Radius.all(half));
        }
    }

    private void drawEvaporatingLetters(GuiGraphicsExtractor ctx, MsdfFont font, float startX, float topY,
                                        float size, long nowMs, float progress, int textColor, float perBlock) {
        float cursorX = startX;
        int[] codePoints = this.text.codePoints().toArray();
        int count = Math.max(1, codePoints.length);
        long elapsed = nowMs - this.spawnTimeMs;
        for (int i = 0; i < codePoints.length; i++) {
            String glyph = new String(Character.toChars(codePoints[i]));
            float glyphWidth = font.getWidth(glyph, size);
            float stagger = (float) i / count * 0.19F;
            float local = Mth.clamp((progress - (VAPORIZE_START + stagger)) / (0.36F - stagger), 0.0F, 1.0F);
            float fade = 1.0F - easeInCubic(local);
            float rise = easeOutCubic(local) * (0.12F + (i % 3) * 0.035F) * perBlock * 0.5F;
            float drift = (float) Math.sin(i * 2.17 + elapsed * 0.004) * 0.035F * local * perBlock * 0.5F;
            float tilt = (float) Math.sin(i * 1.71) * 7.0F * local;
            if (fade > 0.002F) {
                float gx = cursorX + drift;
                float gy = topY - rise;
                int color = withAlpha(textColor, Math.round(255.0F * fade));
                if (tilt != 0.0F) {
                    font.draw(ctx, glyph, gx, gy, color, size, rotated(ctx, gx, gy, tilt));
                } else {
                    font.draw(ctx, glyph, gx, gy, color, size, ctx.pose());
                }
            }
            cursorX += glyphWidth;
        }
    }

    private int glowRgb(float t, long nowMs, LyricGlow glow) {
        if (glow.rainbow) {
            float hue = (((nowMs % 8000L) / 8000.0F) + this.hueSeed + t * 0.30F) % 1.0F;
            return java.awt.Color.HSBtoRGB(hue, 0.60F, 1.0F) & 0xFFFFFF;
        }
        if (glow.gradient) return lerpRgb(glow.colorA, glow.colorB, t);
        return glow.colorA & 0xFFFFFF;
    }

    // ------------------------------------------------------------ animation

    /**
     * Fills the a* fields: text alpha, glow alpha, scale, tilt and offsets for the given animation.
     * The glow follows the text alpha, but when an afterglow is set it fades only down to REMNANT
     * while the text vanishes, and the rest of the fade happens after the text is gone.
     */
    private void computeAnim(String animation, float progress, long elapsed, long afterglowMs) {
        float alpha = 1.0F;
        float scale = 1.0F;
        float tilt = 0.0F;
        float offsetX = 0.0F;
        float outT = 0.0F; // raw 0..1 progress of the fade-out part
        double offsetY = (float) (Math.sin(elapsed * 0.0018) * 0.018) * this.floatHeight;
        boolean vaporizing = false;

        if ("Vaporize".equals(animation) && progress >= VAPORIZE_START) {
            vaporizing = true;
            outT = Mth.clamp((progress - VAPORIZE_START) / (1.0F - VAPORIZE_START), 0.0F, 1.0F);
            alpha = 0.0F; // text is drawn per glyph in this phase
        } else {
            switch (animation) {
                case "Typewriter" -> {
                    if (progress < 0.30F) {
                        float t = easeOutCubic(progress / 0.30F);
                        alpha = t;
                        scale = 0.96F + 0.04F * t;
                        offsetY -= 0.10F * (1.0F - t);
                    } else if (progress >= 0.75F) {
                        outT = (progress - 0.75F) / 0.25F;
                        float t = easeInCubic(outT);
                        alpha = 1.0F - t;
                        offsetY += 0.10F * t;
                    }
                }
                case "PopScale" -> {
                    if (progress < 0.18F) {
                        float t = easeOutBack(progress / 0.18F);
                        alpha = easeOutCubic(progress / 0.18F);
                        scale = 0.35F + 0.65F * t;
                        offsetY -= 0.04F * (1.0F - t);
                    } else if (progress >= 0.80F) {
                        outT = (progress - 0.80F) / 0.20F;
                        float t = easeInCubic(outT);
                        alpha = 1.0F - t;
                        scale = 1.0F - 0.08F * t;
                        offsetY += 0.08F * t;
                    }
                }
                case "KineticSlide" -> {
                    if (progress < 0.20F) {
                        float t = easeOutCubic(progress / 0.20F);
                        alpha = t;
                        offsetY -= 0.18F * (1.0F - t);
                        offsetX = -0.12F * this.tiltSign * (1.0F - t);
                        scale = 0.94F + 0.06F * t;
                        tilt = (1.0F - t) * 5.0F * this.tiltSign;
                    } else if (progress >= 0.80F) {
                        outT = (progress - 0.80F) / 0.20F;
                        float t = easeInCubic(outT);
                        alpha = 1.0F - t;
                        offsetY += 0.16F * t;
                        offsetX += 0.08F * this.tiltSign * t;
                        scale = 1.0F - 0.05F * t;
                    }
                }
                case "Fade" -> {
                    if (progress < 0.15F) {
                        alpha = easeOutCubic(progress / 0.15F);
                    } else if (progress >= 0.80F) {
                        outT = (progress - 0.80F) / 0.20F;
                        alpha = 1.0F - easeInCubic(outT);
                    }
                }
                default -> { // LyricFlow (and the first part of Vaporize)
                    if (progress < 0.18F) {
                        float t = easeOutCubic(progress / 0.18F);
                        alpha = t;
                        offsetY -= 0.16F * (1.0F - t);
                        scale = 0.90F + 0.10F * t;
                    } else if (progress >= 0.72F) {
                        outT = (progress - 0.72F) / 0.28F;
                        float t = easeInCubic(outT);
                        alpha = 1.0F - t;
                        offsetY += 0.20F * t;
                        scale = 1.0F - 0.04F * t;
                    }
                }
            }
        }

        float glowAlpha = alpha;
        if (outT > 0.0F) {
            if (afterglowMs > 0L) {
                float s = outT * outT * (3.0F - 2.0F * outT);
                glowAlpha = 1.0F - (1.0F - REMNANT) * s;
            } else if (vaporizing) {
                glowAlpha = 1.0F - easeInCubic(outT);
            }
        }

        this.aAlpha = Mth.clamp(alpha, 0.0F, 1.0F);
        this.aGlow = Mth.clamp(glowAlpha, 0.0F, 1.0F);
        this.aScale = scale;
        this.aTilt = tilt;
        this.aOffX = offsetX;
        this.aOffY = offsetY;
    }

    // -------------------------------------------------------------- helpers

    private static Matrix3x2f rotated(GuiGraphicsExtractor ctx, float px, float py, float degrees) {
        return new Matrix3x2f(ctx.pose())
            .translate(px, py)
            .rotate((float) Math.toRadians(degrees))
            .translate(-px, -py);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }

    private static int lerpRgb(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (Mth.clamp(r, 0, 255) << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(bl, 0, 255);
    }

    private static float easeOutCubic(float t) { return 1.0F - (float) Math.pow(1.0F - t, 3.0); }
    private static float easeInCubic(float t) { return t * t * t; }
    private static float easeOutBack(float t) {
        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        return 1.0F + c3 * (float) Math.pow(t - 1.0F, 3.0) + c1 * (float) Math.pow(t - 1.0F, 2.0);
    }
}
