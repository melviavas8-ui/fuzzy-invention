package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.cosmetic.SwordCosmeticRenderer;
import klodovka.daamky.client.feature.impl.render.hand.HandOffset;

@Mixin(targets = "net/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState")
public abstract class LayerRenderStateMixin {
    @Shadow
    private ItemQuads quads;

    @Inject(
        method = "submit",
        at = @At(
            value = "INVOKE",
            shift = Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;applyTransform(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)V"
        )
    )
    private void daamky$captureLayerTransform(PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i, int i2, int i3, CallbackInfo callbackInfo) {
        if (HandOffset.isCapturing()) {
            HandOffset handOffset = HandOffset.getInstance();
            if (handOffset != null) {
                handOffset.captureMatrix(matrixStack);
            }
        }
    }

    @Inject(
        method = "submit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"
        )
    )
    private void daamky$captureHandItemBounds(PoseStack matrixStack, SubmitNodeCollector orderedRenderCommandQueue, int i, int i2, int i3, CallbackInfo callbackInfo) {
        if (HandOffset.isCapturing()) {
            HandOffset handOffset = HandOffset.getInstance();
            if (handOffset != null && this.quads != null) {
                handOffset.captureQuads(matrixStack, this.quads.all());
            }
        }
    }

    @WrapOperation(
        method = "submit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"
        )
    )
    private void daamky$cosmeticSword(
        SubmitNodeCollector orderedRenderCommandQueue,
        PoseStack matrixStack,
        ItemDisplayContext itemDisplayContext,
        int i,
        int i2,
        int i3,
        int[] ints,
        ItemQuads quads,
        FoilType glint,
        Operation<Void> operation
    ) {
        boolean flag = SwordCosmeticRenderer.render(matrixStack, orderedRenderCommandQueue, i);
        if (!flag) {
            operation.call(orderedRenderCommandQueue, matrixStack, itemDisplayContext, i, i2, i3, ints, quads, glint);
        }
    }
}
