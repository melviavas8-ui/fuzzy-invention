package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import klodovka.daamky.client.render.EntityMaskRenderer;
import klodovka.daamky.client.render.GuiScale;
import klodovka.daamky.client.render.ProjectionUtil;

public enum DischargeRenderer {
    INSTANCE;

    private static final long START_TIME = System.nanoTime();
    private TextureTarget captureTarget;
    private final PingPongBlurTarget blur = new PingPongBlurTarget("daamky_discharge_blur");

    public void render(PoseStack matrixStack, Camera camera, float f, Entity entity, int i, float f2, float f3, float f4, float f5) {
        Vec3 vec3d = ProjectionUtil.getInterpolatedPos(entity, f);
        Vec3 vec3d2 = vec3d.add(0.0, entity.getBbHeight() * 0.5, 0.0);
        Vector2f vector2f = ProjectionUtil.worldToScreen(vec3d2);
        if (vector2f != null && this.prepareTargets()) {
            float f6 = Mth.lerp((1.0F - Mth.cos(f5)) * 0.5F, f3, f4);
            Vector2f vector2f2 = ProjectionUtil.worldToScreen(vec3d.add(0.0, f6, 0.0));
            float f7 = vector2f2 == null ? -1.0F : 1.0F - vector2f2.y / GuiScale.getScaledHeightInt();
            RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            EntityMaskRenderer.renderEntities(this.captureTarget, matrixStack, camera, f, List.of(entity));
            double d = camera.position().distanceTo(vec3d2);
            float f8 = ProjectionUtil.getPixelsPerBlock(d) / framebuffer.height;
            Vector2f vector2f3 = ProjectionUtil.worldToScreen(vec3d.add(0.0, f3, 0.0));
            Vector2f vector2f4 = ProjectionUtil.worldToScreen(vec3d.add(0.0, f4, 0.0));
            float f9 = vector2f3 != null && vector2f4 != null ? (vector2f3.y - vector2f4.y) / GuiScale.getScaledHeightInt() : (f4 - f3) * f8;
            float f10 = Math.min(ProjectionUtil.getScaledSize(0.07F, d) / 2.0F, 16.0F);
            GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

            try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                FullscreenPass.blitUnflipped(Pipelines.GLOW_MASK, this.blur.getFramebuffer(), this.captureTarget.getColorTextureView(), gpuSampler, f10);
                this.blur.blur(this.blur.getColorView(), f10, f10, gpuSampler);
            }

            int i2 = framebuffer.height;
            FullscreenPass.drawDischargeShell(
                Pipelines.DISCHARGE_SHELL,
                framebuffer.getColorTextureView(),
                this.blur.getColorView(),
                this.captureTarget.getColorTextureView(),
                gpuSampler,
                i,
                getTime(),
                f2,
                vector2f.x / GuiScale.getScaledWidthInt(),
                1.0F - vector2f.y / GuiScale.getScaledHeightInt(),
                f8,
                (float)framebuffer.width / i2,
                f7,
                Mth.sin(f5),
                f5,
                f9
            );
        }
    }

    private static float getTime() {
        return (float)((System.nanoTime() - START_TIME) % 1000000000000L) / 1.0E9F;
    }

    private boolean prepareTargets() {
        Minecraft minecraftClient = Minecraft.getInstance();
        RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
        if (framebuffer != null && framebuffer.getColorTextureView() != null) {
            Window window = minecraftClient.getWindow();
            int i = Math.max(1, window.getWidth());
            int i2 = Math.max(1, window.getHeight());
            if (this.captureTarget == null) {
                this.captureTarget = new TextureTarget("daamky_discharge_capture", i, i2, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            } else if (this.captureTarget.width != i || this.captureTarget.height != i2) {
                this.captureTarget.resize(i, i2);
            }

            this.blur.resize(i / 2, i2 / 2);
            return true;
        } else {
            return false;
        }
    }

    public void reset() {
        if (this.captureTarget != null) {
            this.captureTarget.destroyBuffers();
        }

        this.captureTarget = null;
        this.blur.close();
    }
}
