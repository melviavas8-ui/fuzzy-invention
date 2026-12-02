package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.Minecraft;
import klodovka.daamky.client.render.MeshDrawUtil;

public enum DiskGlassRenderer {
    INSTANCE;

    private TextureTarget captureTarget;
    private final PingPongBlurTarget blur = new PingPongBlurTarget("daamky_disk_glass_blur");

    public void render(float f, MeshData builtBuffer) {
        this.renderWithPipeline(Pipelines.DISK_GLASS, f, builtBuffer);
    }

    public void renderWithPipeline(RenderPipeline renderPipeline, float f, MeshData builtBuffer) {
        if (builtBuffer != null) {
            Minecraft minecraftClient = Minecraft.getInstance();
            RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
            if (framebuffer != null && framebuffer.getColorTextureView() != null) {
                int i = Math.max(1, framebuffer.width);
                int i2 = Math.max(1, framebuffer.height);
                this.captureTarget = ensureTarget(this.captureTarget, "daamky_disk_glass_capture", i, i2);
                this.blur.resize(i, i2);
                GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

                try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                    GpuBufferSlice gpuBufferSlice = BlurRectUniformStorage.write(new BlurRectUniforms(0.0F, 0.0F, 1.0F, 1.0F, 0.0F));
                    FullscreenPass.blitWithUniforms(Pipelines.CLAMP_COPY, this.captureTarget, framebuffer.getColorTextureView(), gpuSampler, gpuBufferSlice);
                    this.blur.blur(this.captureTarget.getColorTextureView(), f, f, gpuSampler);
                }

                MeshDrawUtil.drawWithTexture(renderPipeline, builtBuffer, this.blur.getColorView(), gpuSampler);
            } else {
                builtBuffer.close();
            }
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
