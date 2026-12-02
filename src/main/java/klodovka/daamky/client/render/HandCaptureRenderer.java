package klodovka.daamky.client.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import klodovka.daamky.client.render.shader.GlStateSnapshot;

public final class HandCaptureRenderer {
    private static volatile boolean capturing;
    private static volatile InteractionHand captureHand;
    private static volatile float captureProgress = -1.0F;

    private HandCaptureRenderer() {
    }

    public static boolean isCapturing() {
        return capturing;
    }

    public static InteractionHand getCaptureHand() {
        return captureHand;
    }

    public static float getCaptureProgress() {
        return captureProgress;
    }

    public static void renderHands(TextureTarget simpleFramebuffer, PoseStack matrixStack, float f, FirstPersonHandsAndItemsRenderer renderer, LocalPlayer clientPlayerEntity, int i) {
        renderHandsWith(simpleFramebuffer, matrixStack, f, renderer, clientPlayerEntity, i, null, -1.0F);
    }

    public static void renderHandsMainOnly(
        TextureTarget simpleFramebuffer, PoseStack matrixStack, float f, FirstPersonHandsAndItemsRenderer renderer, LocalPlayer clientPlayerEntity, int i, boolean flag, float f2
    ) {
        if (flag) {
            renderHandsWith(simpleFramebuffer, matrixStack, f, renderer, clientPlayerEntity, i, InteractionHand.MAIN_HAND, f2);
        } else {
            renderHandsWith(simpleFramebuffer, matrixStack, f, renderer, clientPlayerEntity, i, null, f2);
        }
    }

    public static void renderHandsWith(
        TextureTarget simpleFramebuffer,
        PoseStack matrixStack,
        float f,
        FirstPersonHandsAndItemsRenderer renderer,
        LocalPlayer clientPlayerEntity,
        int i,
        InteractionHand hand,
        float f2
    ) {
        PlayerRenderState playerState = HandRenderStateHolder.getPlayerState();
        FirstPersonHandsAndItemsRenderState handsState = HandRenderStateHolder.getHandsState();
        if (renderer != null && clientPlayerEntity != null && playerState != null && handsState != null) {
            Minecraft minecraftClient = Minecraft.getInstance();
            FeatureRenderDispatcher renderDispatcher = minecraftClient.gameRenderer.featureRenderDispatcher();
            GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();
            // Reversed-Z: the near plane is 1.0, so the depth buffer has to be cleared to the far plane.
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(simpleFramebuffer.getColorTexture(), new org.joml.Vector4f(0, 0, 0, 0), simpleFramebuffer.getDepthTexture(), 0.0);
            GpuTextureView gpuTextureView = RenderTargets.color;
            GpuTextureView gpuTextureView2 = RenderTargets.depth;
            RenderTargets.color = simpleFramebuffer.getColorTextureView();
            RenderTargets.depth = simpleFramebuffer.getDepthTextureView();
            capturing = true;
            captureHand = hand;
            captureProgress = f2;

            try {
                SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
                // Vanilla rotates the pose stack in place; capture from a copy so the real hand keeps its transform.
                PoseStack captureStack = new PoseStack();
                captureStack.last().set(matrixStack.last());
                renderer.submitHandsWithItems(f, captureStack, submitNodeStorage, playerState, handsState);

                try (FeatureRenderDispatcher.PreparedFrame frame = renderDispatcher.prepareFrame(submitNodeStorage)) {
                    if (!frame.isEmpty()) {
                        try (RenderPass renderPass = RenderSystem.getDevice()
                                .createCommandEncoder()
                                .createRenderPass(
                                    () -> "daamky hand capture",
                                    simpleFramebuffer.getColorTextureView(),
                                    Optional.empty(),
                                    simpleFramebuffer.getDepthTextureView(),
                                    OptionalDouble.empty()
                                )) {
                            RenderSystem.bindDefaultUniforms(renderPass);
                            FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
                        }
                    }
                }
            } finally {
                capturing = false;
                captureHand = null;
                captureProgress = -1.0F;
                RenderTargets.color = gpuTextureView;
                RenderTargets.depth = gpuTextureView2;
                glStateSnapshot.restore();
            }
        }
    }
}
