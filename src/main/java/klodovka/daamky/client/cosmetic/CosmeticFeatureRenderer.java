package klodovka.daamky.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Util;
import klodovka.daamky.client.feature.impl.render.Cosmetics;
import klodovka.daamky.client.feature.impl.render.TransparentPlayers;
import klodovka.daamky.client.figura.FiguraAvatarManager;
import klodovka.daamky.client.util.color.ColorUtil;

public final class CosmeticFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public CosmeticFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> featureRendererContext) {
        super(featureRendererContext);
    }

    @Override
    public void submit(PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i, AvatarRenderState playerEntityRenderState, float f, float f2) {
        Cosmetic[] cosmetics = playerEntityRenderState.getData(Cosmetics.COSMETICS_KEY);
        if (!playerEntityRenderState.isInvisible || !playerEntityRenderState.isInvisibleToPlayer) {
            if (cosmetics != null) {
                CosmeticModel.Pose pose = playerEntityRenderState.isFallFlying
                    ? CosmeticModel.Pose.GLIDE
                    : (
                        playerEntityRenderState.isVisuallySwimming
                            ? CosmeticModel.Pose.SWIM
                            : (
                                playerEntityRenderState.isCrouching
                                    ? CosmeticModel.Pose.SNEAK
                                    : (playerEntityRenderState.walkAnimationSpeed > 0.15F ? CosmeticModel.Pose.MOVE : CosmeticModel.Pose.IDLE)
                            )
                    );
                double d = Util.getMillis() / 1000.0;
                int i2 = LivingEntityRenderer.getOverlayCoords(playerEntityRenderState, 0.0F);
                int i3 = ColorUtil.multiplyAlpha(-1, TransparentPlayers.getRenderAlpha());
                PlayerModel playerEntityModel = this.getParentModel();
                float f3 = Cosmetic.headLift(FiguraAvatarManager.getHeadHeight(playerEntityRenderState));

                for (Cosmetic cosmetic : cosmetics) {
                    if (cosmetic != null && cosmetic.anchor() != Cosmetic.Anchor.HAND) {
                        matrixStack.pushPose();
                        switch (cosmetic.anchor()) {
                            case HEAD:
                            case HEAD_TOP:
                                playerEntityModel.head.translateAndRotate(matrixStack);
                                break;
                            case BODY:
                                playerEntityModel.body.translateAndRotate(matrixStack);
                            case ROOT:
                            case HAND:
                        }

                        float f4 = cosmetic.isOnHead() ? f3 : 0.0F;
                        matrixStack.translate(cosmetic.offsetX(), cosmetic.anchor().getYOffset() - cosmetic.offsetY() - f4, cosmetic.offsetZ());
                        matrixStack.scale(cosmetic.scale(), cosmetic.scale(), cosmetic.scale());
                        orderedRenderCommandQueue.submitCustomGeometry(matrixStack, cosmetic.layer(), (entry, vertexConsumer) -> cosmetic.model().render(entry, vertexConsumer, pose, d, i, i2, i3));
                        matrixStack.popPose();
                    }
                }
            }
        }
    }
}
