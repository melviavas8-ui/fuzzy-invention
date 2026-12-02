package klodovka.daamky.client.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import klodovka.daamky.client.render.shader.GlStateSnapshot;

public final class EntityMaskRenderer {
    private EntityMaskRenderer() {
    }

    public static void renderEntities(TextureTarget simpleFramebuffer, PoseStack matrixStack, Camera camera, float f, List<Entity> entities) {
        Minecraft minecraftClient = Minecraft.getInstance();
        EntityRenderDispatcher entityRenderManager = minecraftClient.getEntityRenderDispatcher();
        FeatureRenderDispatcher renderDispatcher = minecraftClient.gameRenderer.featureRenderDispatcher();
        Vec3 vec3d = camera.position();
        CameraRenderState cameraRenderState = new CameraRenderState();
        cameraRenderState.orientation = camera.rotation();
        GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(simpleFramebuffer.getColorTexture(), new Vector4f(0, 0, 0, 0), simpleFramebuffer.getDepthTexture(), 0.0);
        GpuTextureView gpuTextureView = RenderTargets.color;
        GpuTextureView gpuTextureView2 = RenderTargets.depth;
        RenderTargets.color = simpleFramebuffer.getColorTextureView();
        RenderTargets.depth = simpleFramebuffer.getDepthTextureView();
        SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();

        try {
            for (Entity entity : entities) {
                EntityRenderer entityRenderer = entityRenderManager.getRenderer(entity);
                if (entityRenderer != null) {
                    EntityRenderState entityRenderState = entityRenderer.createRenderState(entity, f);
                    List list = List.copyOf(entityRenderState.shadowPieces);
                    Component text = entityRenderState.nameTag;
                    int i = entityRenderState.outlineColor;
                    entityRenderState.nameTag = null;
                    entityRenderState.outlineColor = 0;
                    entityRenderState.shadowPieces.clear();
                    Vec3 vec3d2 = ProjectionUtil.getInterpolatedPos(entity, f);
                    entityRenderManager.submit(entityRenderState, cameraRenderState, vec3d2.x - vec3d.x, vec3d2.y - vec3d.y, vec3d2.z - vec3d.z, matrixStack, submitNodeStorage);
                    entityRenderState.shadowPieces.addAll(list);
                    entityRenderState.nameTag = text;
                    entityRenderState.outlineColor = i;
                }
            }

            try (
                FeatureRenderDispatcher.PreparedFrame frame = renderDispatcher.prepareFrame(submitNodeStorage);
                RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Entity mask", simpleFramebuffer.getColorTextureView(), Optional.empty(), simpleFramebuffer.getDepthTextureView(), OptionalDouble.empty());
            ) {
                RenderSystem.bindDefaultUniforms(renderPass);
                FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
            }
        } finally {
            RenderTargets.color = gpuTextureView;
            RenderTargets.depth = gpuTextureView2;
            glStateSnapshot.restore();
        }
    }
}
