package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.util.Util;
import klodovka.daamky.client.util.math.FixedRateLimiter;
import klodovka.daamky.client.util.math.StopWatch;

public enum ShapeBlur {
    INSTANCE;

    private static final int LEVEL_COUNT = 3;
    public static int downscale = 2;
    private static final BlurLevel[] LEVELS = new BlurLevel[]{new BlurLevel(1.1F, 2), new BlurLevel(1.0F, 3), new BlurLevel(1.4F, 4)};
    private static final long FRAME_INTERVAL_60_NS = 16666666L;
    private static final long FRAME_INTERVAL_144_NS = 6944444L;
    private final TextureTarget[] levelTargets = new TextureTarget[3];
    private final StopWatch[] levelUsageTimers = Stream.generate(StopWatch::new).limit(3L).toArray(StopWatch[]::new);
    private final boolean[] levelActive = new boolean[3];
    private TextureTarget[] mipTargets = new TextureTarget[0];
    private final List<TextureTarget> regionTargets = new ArrayList<>();
    private final List<GpuTextureView> regionViews = new ArrayList<>();
    private final List<Integer> regionLevels = new ArrayList<>();
    private final List<float[]> regionBounds = new ArrayList<>();
    private final List<ShapeBlur.RegionSnapshot> regionSnapshots = new ArrayList<>();
    private int regionCount = 0;
    private TextureTarget clampTarget;
    private final FixedRateLimiter limiter = new FixedRateLimiter();

    public void reset() {
        for (int i = 0; i < 3; i++) {
            deleteTarget(this.levelTargets[i]);
            this.levelTargets[i] = null;
            this.levelActive[i] = false;
        }

        TextureTarget[] simpleFramebuffers = this.mipTargets;
        int i2 = simpleFramebuffers.length;

        for (int i3 = 0; i3 < i2; i3++) {
            deleteTarget(simpleFramebuffers[i3]);
        }

        this.mipTargets = new TextureTarget[0];
        deleteTarget(this.clampTarget);
        this.clampTarget = null;
        Iterator iterator2 = this.regionTargets.iterator();

        while (iterator2.hasNext()) {
            deleteTarget((TextureTarget)iterator2.next());
        }

        this.regionTargets.clear();
        this.regionViews.clear();
        this.regionLevels.clear();
        this.regionBounds.clear();
        this.regionSnapshots.clear();
        this.regionCount = 0;
    }

    public void beginFrame() {
        this.regionCount = 0;
    }

    public void update() {
        this.limiter.run(60, this::updateBlurLevels);
    }

    private void updateBlurLevels() {
        RenderTarget framebuffer = getMainFramebuffer();
        if (framebuffer != null) {
            boolean flag = false;

            for (int i = 0; i < 3; i++) {
                this.levelActive[i] = !this.levelUsageTimers[i].hasPassed(250.0);
                flag |= this.levelActive[i];
            }

            if (flag) {
                Window window = Minecraft.getInstance().getWindow();
                int i2 = Math.max(1, window.getWidth() / downscale);
                int i3 = Math.max(1, window.getHeight() / downscale);
                GpuTextureView gpuTextureView = framebuffer.getColorTextureView();

                try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                    for (int i4 = 0; i4 < 3; i4++) {
                        if (this.levelActive[i4]) {
                            this.levelTargets[i4] = ensureTarget(this.levelTargets[i4], "daamky_shape_blur_l" + i4, i2, i3);
                            this.blur(gpuTextureView, true, getPassCount(i4), LEVELS[i4].offset(), LEVELS[i4].offset() * downscale, this.levelTargets[i4]);
                        }
                    }
                }
            }
        }
    }

    private static int getPassCount(int i) {
        int i2 = 31 - Integer.numberOfLeadingZeros(Math.max(1, downscale));
        return Math.max(1, LEVELS[i].depth() + 1 - i2);
    }

    private void blur(GpuTextureView gpuTextureView, boolean flag, int i, float f, float f2, TextureTarget simpleFramebuffer) {
        this.ensureMipTargets(i, simpleFramebuffer.width, simpleFramebuffer.height);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        GpuTextureView gpuTextureView2 = gpuTextureView;

        for (int i2 = 0; i2 < i; i2++) {
            if (i2 == 0 && flag) {
                FullscreenPass.blitUnflipped(Pipelines.BLUR_DOWN, this.mipTargets[i2], gpuTextureView2, gpuSampler, f2);
            } else {
                FullscreenPass.blit(Pipelines.BLUR_DOWN, this.mipTargets[i2], gpuTextureView2, gpuSampler, i2 == 0 ? f2 : f);
            }

            gpuTextureView2 = this.mipTargets[i2].getColorTextureView();
        }

        for (int i3 = i - 2; i3 >= 0; i3--) {
            FullscreenPass.blit(Pipelines.BLUR_UP, this.mipTargets[i3], this.mipTargets[i3 + 1].getColorTextureView(), gpuSampler, f);
        }

        FullscreenPass.blit(Pipelines.BLUR_UP, simpleFramebuffer, this.mipTargets[0].getColorTextureView(), gpuSampler, f);
    }

    private void ensureMipTargets(int i, int i2, int i3) {
        if (this.mipTargets.length < i) {
            this.mipTargets = Arrays.copyOf(this.mipTargets, i);
        }

        for (int i4 = 0; i4 < i; i4++) {
            this.mipTargets[i4] = ensureTarget(
                this.mipTargets[i4], "daamky_shape_blur_mip" + i4, Math.max(1, i2 >> i4 + 1), Math.max(1, i3 >> i4 + 1)
            );
        }
    }

    public int allocateRegion(int i, float f, float f2, float f3, float f4, float f5) {
        Window window = Minecraft.getInstance().getWindow();
        int i2 = Math.max(1, window.getWidth() / downscale);
        int i3 = Math.max(1, window.getHeight() / downscale);
        int i4 = this.regionCount++;

        while (this.regionTargets.size() <= i4) {
            this.regionTargets.add(new TextureTarget("daamky_shape_blur_2d_res_" + this.regionTargets.size(), i2, i3, GpuFormat.RGBA8_UNORM, null));
            this.regionViews.add(null);
            this.regionLevels.add(0);
            this.regionBounds.add(null);
            this.regionSnapshots.add(null);
        }

        TextureTarget simpleFramebuffer = this.regionTargets.get(i4);
        if (simpleFramebuffer.width != i2 || simpleFramebuffer.height != i3) {
            simpleFramebuffer.resize(i2, i3);
            this.regionSnapshots.set(i4, null);
        }

        this.regionViews.set(i4, simpleFramebuffer.getColorTextureView());
        this.regionLevels.set(i4, clampLevel(i));
        this.regionBounds.set(i4, new float[]{f, f2, f3, f4, f5});
        return i4;
    }

    private TextureSetup getRegionTexture(int i) {
        if (i >= 0 && i < this.regionViews.size()) {
            GpuTextureView gpuTextureView = this.regionViews.get(i);
            if (gpuTextureView != null) {
                if (gpuTextureView.isClosed()) {
                    return null;
                }

                return TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            }
        }

        return null;
    }

    public int findRegion(GpuTextureView gpuTextureView) {
        if (gpuTextureView == null) {
            return -1;
        }

        for (int i = 0; i < this.regionViews.size(); i++) {
            if (this.regionViews.get(i) == gpuTextureView) {
                return i;
            }
        }

        return -1;
    }

    public boolean needsRegionUpdate(int i) {
        return i >= 0 && i < this.regionTargets.size() ? this.isRegionStale(i, Util.getNanos()) : false;
    }

    private boolean isRegionStale(int i, long l) {
        ShapeBlur.RegionSnapshot regionSnapshot = this.regionSnapshots.get(i);
        if (regionSnapshot == null) {
            return true;
        } else {
            float[] floats = this.regionBounds.get(i);
            if (regionSnapshot.level() == this.regionLevels.get(i) && !boundsChangedSignificantly(regionSnapshot.bounds(), floats)) {
                boolean flag = !Arrays.equals(regionSnapshot.bounds(), floats);
                return l - regionSnapshot.timeNs() >= (flag ? 6944444L : 16666666L);
            } else {
                return true;
            }
        }
    }

    private static boolean boundsChangedSignificantly(float[] floats, float[] floats2) {
        if (floats != null && floats2 != null) {
            float f = Math.max(0.0F, Math.min(floats[2], floats2[2]) - Math.max(floats[0], floats2[0]));
            float f2 = Math.max(0.0F, Math.min(floats[3], floats2[3]) - Math.max(floats[1], floats2[1]));
            float f3 = f * f2;
            float f4 = Math.max(0.0F, floats[2] - floats[0]) * Math.max(0.0F, floats[3] - floats[1]);
            float f5 = Math.max(0.0F, floats2[2] - floats2[0]) * Math.max(0.0F, floats2[3] - floats2[1]);
            float f6 = f4 + f5 - f3;
            return f6 > 1.0E-9F && f3 / f6 < 0.75F;
        } else {
            return floats != floats2;
        }
    }

    public void renderRegion(int i, RenderTarget framebuffer) {
        if (i >= 0 && i < this.regionTargets.size()) {
            if (framebuffer != null && framebuffer.getColorTexture() != null && framebuffer.getColorTextureView() != null && !framebuffer.getColorTextureView().isClosed()) {
                TextureTarget simpleFramebuffer = this.regionTargets.get(i);
                if (simpleFramebuffer != null) {
                    long l = Util.getNanos();
                    if (this.isRegionStale(i, l)) {
                        float[] floats = this.regionBounds.get(i);
                        int i2 = this.regionLevels.get(i);
                        this.blurRegion(framebuffer, simpleFramebuffer, floats, i2);
                        this.regionSnapshots.set(i, new ShapeBlur.RegionSnapshot(l, i2, floats));
                    }
                }
            }
        }
    }

    private void blurRegion(RenderTarget framebuffer, TextureTarget simpleFramebuffer, float[] floats, int i) {
        BlurLevel blurLevel = LEVELS[i];
        GpuTextureView gpuTextureView = framebuffer.getColorTextureView();
        boolean flag = true;
        float f = blurLevel.offset() * downscale;

        try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
            if (floats != null && floats[2] > floats[0] && floats[3] > floats[1]) {
                this.clampTarget = ensureTarget(this.clampTarget, "daamky_shape_blur_clamp", simpleFramebuffer.width, simpleFramebuffer.height);
                GpuBufferSlice gpuBufferSlice = BlurRectUniformStorage.write(new BlurRectUniforms(floats[0], floats[1], floats[2], floats[3], floats[4]));
                FullscreenPass.blitWithUniformsUnflipped(
                    Pipelines.CLAMP_COPY, this.clampTarget, gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR), gpuBufferSlice
                );
                gpuTextureView = this.clampTarget.getColorTextureView();
                flag = false;
                f = blurLevel.offset();
            }

            this.blur(gpuTextureView, flag, getPassCount(i), blurLevel.offset(), f, simpleFramebuffer);
        }
    }

    public TextureSetup getBlurTexture(int i, boolean flag, float f, float f2, float f3, float f4, float f5) {
        int i2 = clampLevel(i);
        if (flag) {
            int i3 = this.allocateRegion(i2, f, f2, f3, f4, f5);
            TextureSetup textureSetup = this.getRegionTexture(i3);
            if (textureSetup != null) {
                return textureSetup;
            }
        }

        this.levelUsageTimers[i2].reset();
        if (!this.levelActive[i2]) {
            return null;
        }

        TextureTarget simpleFramebuffer = this.levelTargets[i2];
        return simpleFramebuffer != null && simpleFramebuffer.getColorTextureView() != null && !simpleFramebuffer.getColorTextureView().isClosed()
            ? TextureSetup.singleTexture(simpleFramebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
            : null;
    }

    private static int clampLevel(int i) {
        if (i < 0) {
            return 0;
        } else {
            return i >= 3 ? 2 : i;
        }
    }

    private static RenderTarget getMainFramebuffer() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient == null) {
            return null;
        }

        RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
        if (framebuffer != null && framebuffer.getColorTexture() != null) {
            if (framebuffer.getColorTexture().getFormat() != GpuFormat.RGBA8_UNORM) {
                return null;
            }

            if (framebuffer.getColorTextureView() != null) {
                if (framebuffer.getColorTextureView().isClosed()) {
                    return null;
                }

                return framebuffer;
            }
        }

        return null;
    }

    private static TextureTarget ensureTarget(TextureTarget simpleFramebuffer, String string, int i, int i2) {
        if (simpleFramebuffer == null) {
            return new TextureTarget(string, i, i2, GpuFormat.RGBA8_UNORM, null);
        }

        if (simpleFramebuffer.width != i || simpleFramebuffer.height != i2) {
            simpleFramebuffer.resize(i, i2);
        }

        return simpleFramebuffer;
    }

    private static void deleteTarget(TextureTarget simpleFramebuffer) {
        if (simpleFramebuffer != null) {
            simpleFramebuffer.destroyBuffers();
        }
    }

    record RegionSnapshot(long timeNs, int level, float[] bounds) {
    }
}
