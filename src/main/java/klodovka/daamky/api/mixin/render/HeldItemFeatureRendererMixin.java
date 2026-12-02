package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import klodovka.daamky.client.cosmetic.SwordCosmeticRenderer;
import klodovka.daamky.client.feature.impl.render.Cosmetics;

@Mixin(ItemInHandLayer.class)
public abstract class HeldItemFeatureRendererMixin {
    @WrapOperation(
        method = "submitArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
        )
    )
    private void daamky$cosmeticSword(
        ItemStackRenderState itemRenderState,
        PoseStack matrixStack,
        SubmitNodeCollector orderedRenderCommandQueue,
        int i,
        int i2,
        int i3,
        Operation<Void> operation,
        @Local(argsOnly = true) ArmedEntityRenderState armedEntityRenderState,
        @Local(argsOnly = true) ItemStack itemStack
    ) {
        SwordCosmeticRenderer.prepare(armedEntityRenderState.getData(Cosmetics.COSMETICS_KEY), itemStack);

        try {
            operation.call(itemRenderState, matrixStack, orderedRenderCommandQueue, i, i2, i3);
        } finally {
            SwordCosmeticRenderer.clear();
        }
    }
}
