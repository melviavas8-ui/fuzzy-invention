package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.render.Cosmetics;
import klodovka.daamky.client.feature.impl.render.TransparentPlayers;

@Mixin(CapeLayer.class)
public abstract class CapeFeatureRendererMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void daamky$hideUnderBackpack(
        PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i, AvatarRenderState playerEntityRenderState, float f, float f2, CallbackInfo callbackInfo
    ) {
        if (Cosmetics.hasBodywear(playerEntityRenderState.getData(Cosmetics.COSMETICS_KEY))) {
            callbackInfo.cancel();
        }
    }

    @Redirect(
        method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entitySolid(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
        )
    )
    private RenderType daamky$capeLayer(Identifier identifier) {
        return TransparentPlayers.getRenderAlpha() < 1.0F ? RenderTypes.entityTranslucent(identifier) : RenderTypes.entitySolid(identifier);
    }

    @Redirect(
        method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;III)V"
        )
    )
    private void daamky$capeAlpha(
        SubmitNodeCollector submitNodeCollector, Model model, Object object, PoseStack matrixStack, RenderType renderLayer, int lightCoords, int overlayCoords, int outlineColor
    ) {
        TransparentPlayers transparentPlayers = TransparentPlayers.getInstance();
        if (transparentPlayers != null && !(TransparentPlayers.getRenderAlpha() >= 1.0F)) {
            submitNodeCollector.submitModel(model, object, matrixStack, renderLayer, lightCoords, overlayCoords, transparentPlayers.applyRenderAlpha(-1), null, outlineColor);
        } else {
            submitNodeCollector.submitModel(model, object, matrixStack, renderLayer, lightCoords, overlayCoords, outlineColor);
        }
    }
}
