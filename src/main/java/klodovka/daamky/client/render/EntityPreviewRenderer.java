package klodovka.daamky.client.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import klodovka.daamky.api.mixin.accessor.SpecialGuiElementRendererAccessor;
import klodovka.daamky.client.render.shader.FullscreenPass;
import klodovka.daamky.client.render.shader.GlStateSnapshot;
import klodovka.daamky.client.render.shader.PingPongBlurTarget;
import klodovka.daamky.client.render.shader.Pipelines;

public final class EntityPreviewRenderer extends PictureInPictureRenderer<EntityPreviewState> {
    private final EntityRenderDispatcher entityRenderDispatcher;
    private TextureTarget glowSharpTarget;
    private final PingPongBlurTarget glowBlur = new PingPongBlurTarget("daamky_preview_glow_blur");

    public EntityPreviewRenderer(EntityRenderDispatcher entityRenderManager) {
        this.entityRenderDispatcher = entityRenderManager;
    }

    public EntityPreviewRenderer(Object ignored, EntityRenderDispatcher entityRenderManager) {
        this(entityRenderManager);
    }

    @Override
    public Class<EntityPreviewState> getRenderStateClass() {
        return EntityPreviewState.class;
    }

    @Override
    public String getTextureLabel() {
        return "daamky_entity_preview";
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected void blitTexture(EntityPreviewState entityPreviewState, GuiRenderState guiRenderState) {
        SpecialGuiElementRendererAccessor specialGuiElementRendererAccessor = (SpecialGuiElementRendererAccessor)(Object)this;
        GpuTextureView gpuTextureView = specialGuiElementRendererAccessor.daamky$getTextureView();
        if (gpuTextureView != null) {
            boolean flag = entityPreviewState.chamsTint() >>> 24 != 0;
            boolean flag2 = entityPreviewState.glowTint() >>> 24 != 0;
            if (flag) {
                this.renderChams(entityPreviewState);
            }
            if (flag2) {
                this.renderGlow(entityPreviewState);
            }

            int i = Mth.clamp(Math.round(entityPreviewState.alpha() * 255.0F), 0, 255);
            if (i != 0) {
                int i2 = i << 24 | i << 16 | i << 8 | i;
                TextureSetup textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
                float f = GlStateSnapshot.isOpenGl() ? 1.0F : 0.0F;
                guiRenderState.addBlitToCurrentLayer(
                    new BlitRenderState(
                        RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
                        textureSetup,
                        entityPreviewState.pose(),
                        entityPreviewState.x0(),
                        entityPreviewState.y0(),
                        entityPreviewState.x1(),
                        entityPreviewState.y1(),
                        0.0F,
                        1.0F,
                        f,
                        1.0F - f,
                        i2,
                        entityPreviewState.scissorArea(),
                        null
                    )
                );
            }
        }
    }

    @Override
    protected void renderToTexture(EntityPreviewState entityPreviewState, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector) {
        Minecraft minecraftClient = Minecraft.getInstance();
        minecraftClient.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        Vector3f vector3f = entityPreviewState.translation();
        matrixStack.translate(vector3f.x, vector3f.y, vector3f.z);
        matrixStack.rotate(entityPreviewState.rotation());
        Quaternionf quaternionf = entityPreviewState.overrideCameraAngle();
        CameraRenderState cameraRenderState = new CameraRenderState();
        if (quaternionf != null) {
            cameraRenderState.orientation = quaternionf.conjugate(new Quaternionf()).rotateY((float) Math.PI);
        }

        if (!entityPreviewState.hideModel()) {
            this.entityRenderDispatcher.submit(entityPreviewState.renderState(), cameraRenderState, 0.0, 0.0, 0.0, matrixStack, submitNodeCollector);
        }

        Consumer<PoseStack> consumer = entityPreviewState.overlay();
        if (consumer != null) {
            matrixStack.pushPose();
            try {
                consumer.accept(matrixStack);
            } finally {
                matrixStack.popPose();
            }
        }
    }

    private void renderChams(EntityPreviewState entityPreviewState) {
        SpecialGuiElementRendererAccessor specialGuiElementRendererAccessor = (SpecialGuiElementRendererAccessor)(Object)this;
        GpuTexture gpuTexture = specialGuiElementRendererAccessor.daamky$getTexture();
        GpuTextureView gpuTextureView = specialGuiElementRendererAccessor.daamky$getTextureView();
        if (gpuTexture != null && gpuTextureView != null) {
            CameraRenderState cameraRenderState = new CameraRenderState();
            Quaternionf quaternionf = entityPreviewState.overrideCameraAngle();
            if (quaternionf != null) {
                cameraRenderState.orientation = quaternionf.conjugate(new Quaternionf()).rotateY((float) Math.PI);
            }
            PoseStack matrixStack = new PoseStack();
            Vector3f vector3f = entityPreviewState.translation();
            matrixStack.translate(vector3f.x, vector3f.y, vector3f.z);
            matrixStack.rotate(entityPreviewState.rotation());
            ModelChamsRenderer.INSTANCE.renderPreview(
                entityPreviewState.renderState(),
                cameraRenderState,
                matrixStack,
                gpuTexture,
                gpuTextureView,
                entityPreviewState.chamsTint(),
                entityPreviewState.chamsStyle(),
                entityPreviewState.chamsSpeed(),
                entityPreviewState.chamsScale()
            );
        }
    }

    private void renderGlow(EntityPreviewState entityPreviewState) {
        SpecialGuiElementRendererAccessor specialGuiElementRendererAccessor = (SpecialGuiElementRendererAccessor)(Object)this;
        GpuTexture gpuTexture = specialGuiElementRendererAccessor.daamky$getTexture();
        GpuTextureView gpuTextureView = specialGuiElementRendererAccessor.daamky$getTextureView();
        if (gpuTexture != null && gpuTextureView != null) {
            int i = gpuTexture.getWidth(0);
            int i2 = gpuTexture.getHeight(0);
            this.glowSharpTarget = ensureTarget(this.glowSharpTarget, "daamky_preview_glow_sharp", i, i2);
            this.glowBlur.resize(i, i2);
            GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            float f = entityPreviewState.glowRadius();

            try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                FullscreenPass.blitUnflipped(Pipelines.GLOW_MASK, this.glowSharpTarget, gpuTextureView, gpuSampler, f);
                this.glowBlur.blur(this.glowSharpTarget.getColorTextureView(), f, f, gpuSampler);
            }

            FullscreenPass.drawGlowComposite(
                Pipelines.GLOW_GUI_COMPOSITE,
                gpuTextureView,
                this.glowBlur.getColorView(),
                this.glowSharpTarget.getColorTextureView(),
                gpuSampler,
                entityPreviewState.glowTint()
            );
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

    @Override
    public void close() {
        if (this.glowSharpTarget != null) {
            this.glowSharpTarget.destroyBuffers();
        }

        this.glowBlur.close();
        this.glowSharpTarget = null;
        super.close();
    }
}
