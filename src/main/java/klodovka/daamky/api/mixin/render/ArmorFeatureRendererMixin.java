package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.figura.FiguraAvatarManager;

@Mixin(HumanoidArmorLayer.class)
public class ArmorFeatureRendererMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void daamky$skipArmorUnderModel(
        PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i, HumanoidRenderState bipedEntityRenderState, float f, float f2, CallbackInfo callbackInfo
    ) {
        if (FiguraAvatarManager.hasCustomAvatar(bipedEntityRenderState)) {
            callbackInfo.cancel();
        }
    }
}
