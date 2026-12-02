package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.GpuFormat;

import klodovka.daamky.client.render.RenderTargets;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import klodovka.daamky.client.render.EntityMaskRenderer;
import klodovka.daamky.client.util.color.ColorUtil;

public enum EntityWarpRenderer {
    INSTANCE;

    private TextureTarget maskTarget;
    private TextureTarget captureTarget;
    private final PingPongBlurTarget blurTarget = new PingPongBlurTarget("daamky_entity_warp_blur");

    public void renderEntities(PoseStack matrixStack, Camera camera, float f, List<Entity> entities, float f2, float f3, int i) {
        if (!entities.isEmpty() && !(f2 <= 0.002F) && this.ensureTargets()) {
            EntityMaskRenderer.renderEntities(this.maskTarget, matrixStack, camera, f, entities);
            this.composite(Pipelines.ENTITY_WARP, f2, f3, i, null);
        }
    }

    public void render(float f, float f2, int i, Runnable runnable) {
        this.renderWithPipeline(Pipelines.ENTITY_WARP, f, f2, i, runnable);
    }

    public void renderWithPipeline(RenderPipeline renderPipeline, float f, float f2, int i, Runnable runnable) {
        this.renderWithPipeline(renderPipeline, f, f2, i, null, runnable);
    }

    public void renderWithPipeline(RenderPipeline renderPipeline, float f, float f2, int i, Float floatValue, Runnable runnable) {
        if (!(f <= 0.002F) && this.ensureTargets()) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.maskTarget.getColorTexture(), new org.joml.Vector4f(0, 0, 0, 0));
            GpuTextureView gpuTextureView = RenderTargets.color;
            RenderTargets.color = this.maskTarget.getColorTextureView();

            try {
                runnable.run();
            } finally {
                RenderTargets.color = gpuTextureView;
            }

            this.composite(renderPipeline, f, f2, i, floatValue);
        }
    }

    private boolean ensureTargets() {
        Minecraft minecraftClient = Minecraft.getInstance();
        RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
        if (framebuffer != null && framebuffer.getColorTextureView() != null) {
            Window window = minecraftClient.getWindow();
            int i = Math.max(1, window.getWidth());
            int i2 = Math.max(1, window.getHeight());
            this.maskTarget = ensureFramebuffer(this.maskTarget, "daamky_entity_warp_mask", i, i2, true);
            this.captureTarget = ensureFramebuffer(this.captureTarget, "daamky_entity_warp_capture", i, i2, false);
            this.blurTarget.resize(i, i2);
            return true;
        } else {
            return false;
        }
    }

    private void composite(RenderPipeline renderPipeline, float f, float f2, int i, Float floatValue) {
        RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

        try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
            GpuBufferSlice gpuBufferSlice = BlurRectUniformStorage.write(new BlurRectUniforms(0.0F, 0.0F, 1.0F, 1.0F, 0.0F));
            FullscreenPass.blitWithUniformsUnflipped(Pipelines.CLAMP_COPY, this.captureTarget, framebuffer.getColorTextureView(), gpuSampler, gpuBufferSlice);
            this.blurTarget.blurFirstPassAlt(this.maskTarget.getColorTextureView(), f2, f2, gpuSampler);
        }

        FullscreenPass.drawGlowCompositeWithFlame(
            renderPipeline,
            framebuffer.getColorTextureView(),
            this.captureTarget.getColorTextureView(),
            this.blurTarget.getColorView(),
            gpuSampler,
            ColorUtil.setAlpha(i, Math.round(Math.min(f, 1.0F) * 255.0F)),
            floatValue
        );
    }

    private static TextureTarget ensureFramebuffer(TextureTarget simpleFramebuffer, String string, int i, int i2, boolean flag) {
        if (simpleFramebuffer == null) {
            return new TextureTarget(string, i, i2, GpuFormat.RGBA8_UNORM, flag ? GpuFormat.D32_FLOAT : null);
        }

        if (simpleFramebuffer.width != i || simpleFramebuffer.height != i2) {
            simpleFramebuffer.resize(i, i2);
        }

        return simpleFramebuffer;
    }
}
