package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import klodovka.daamky.client.render.shader.FullscreenPass;
import klodovka.daamky.client.render.shader.Pipelines;

public enum GooRenderer {
    INSTANCE;

    private static final int MIN_PASSES = 2;
    private static final float BLUR_OFFSET = 1.2F;
    private static final int DOWNSCALE = 2;
    private static final int MAX_PASSES = 5;
    private TextureTarget captureTarget;
    private TextureTarget resultTarget;
    private TextureTarget[] mipTargets = new TextureTarget[0];

    public void render(int i, float f, Runnable runnable) {
        RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (framebuffer != null && framebuffer.getColorTextureView() != null) {
            this.ensureTargets();
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.captureTarget.getColorTexture(), new org.joml.Vector4f(0, 0, 0, 0));
            GpuTextureView gpuTextureView = RenderTargets.color;
            RenderTargets.color = this.captureTarget.getColorTextureView();

            try {
                runnable.run();
            } finally {
                RenderTargets.color = gpuTextureView;
            }

            int i2 = 2 + Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 3.0F);
            GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

            try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                this.ensureMips(i2);
                FullscreenPass.blitUnflipped(Pipelines.AMBIENCE_BLUR_DOWN, this.mipTargets[0], this.captureTarget.getColorTextureView(), gpuSampler, 1.2F);

                for (int i3 = 1; i3 < i2; i3++) {
                    FullscreenPass.blit(Pipelines.AMBIENCE_BLUR_DOWN, this.mipTargets[i3], this.mipTargets[i3 - 1].getColorTextureView(), gpuSampler, 1.2F);
                }

                for (int i4 = i2 - 2; i4 >= 0; i4--) {
                    FullscreenPass.blit(Pipelines.AMBIENCE_BLUR_UP, this.mipTargets[i4], this.mipTargets[i4 + 1].getColorTextureView(), gpuSampler, 1.2F);
                }

                FullscreenPass.blit(Pipelines.AMBIENCE_BLUR_UP, this.resultTarget, this.mipTargets[0].getColorTextureView(), gpuSampler, 1.2F);
            }

            FullscreenPass.compositeUnflipped(Pipelines.GOO_COMPOSITE, framebuffer.getColorTextureView(), this.resultTarget.getColorTextureView(), gpuSampler, i);
        }
    }

    public void reset() {
        if (this.captureTarget != null) {
            this.captureTarget.destroyBuffers();
        }

        if (this.resultTarget != null) {
            this.resultTarget.destroyBuffers();
        }

        for (TextureTarget simpleFramebuffer : this.mipTargets) {
            if (simpleFramebuffer != null) {
                simpleFramebuffer.destroyBuffers();
            }
        }

        this.captureTarget = null;
        this.resultTarget = null;
        this.mipTargets = new TextureTarget[0];
    }

    private void ensureTargets() {
        Window window = Minecraft.getInstance().getWindow();
        int i = Math.max(1, window.getWidth() / 2);
        int i2 = Math.max(1, window.getHeight() / 2);
        this.captureTarget = ensureTarget(this.captureTarget, "daamky_goo_capture", i, i2);
        this.resultTarget = ensureTarget(this.resultTarget, "daamky_goo_result", i, i2);
    }

    private void ensureMips(int i) {
        int i2 = this.resultTarget.width;
        int i3 = this.resultTarget.height;
        if (this.mipTargets.length < i) {
            this.mipTargets = Arrays.copyOf(this.mipTargets, i);
        }

        for (int i4 = 0; i4 < i; i4++) {
            this.mipTargets[i4] = ensureTarget(this.mipTargets[i4], "daamky_goo_mip" + i4, Math.max(1, i2 >> i4 + 1), Math.max(1, i3 >> i4 + 1));
        }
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
}
