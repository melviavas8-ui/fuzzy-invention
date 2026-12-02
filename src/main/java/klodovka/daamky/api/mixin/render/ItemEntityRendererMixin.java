package klodovka.daamky.api.mixin.render;

import org.joml.Matrix4f;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.duck.TumbleHolder;
import klodovka.daamky.api.duck.TumbleState;
import klodovka.daamky.client.feature.impl.render.ItemPhysics;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void daamky$captureTumble(ItemEntity itemEntity, ItemEntityRenderState itemEntityRenderState, float f, CallbackInfo callbackInfo) {
        TumbleState tumbleState = (TumbleState)itemEntityRenderState;
        boolean flag;
        if (ItemPhysics.isActive()) {
            flag = !itemEntityRenderState.item.isEmpty();
        } else {
            flag = false;
        }

        tumbleState.daamky$setTumbling(flag);
        if (flag) {
            boolean flag2 = daamky$isFlat(itemEntityRenderState.item.getModelBoundingBox());
            tumbleState.daamky$setTumblePitch(((TumbleHolder)itemEntity).daamky$tumble().getAngle(f, flag2));
        }
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void daamky$placeTumbled(
        PoseStack matrixStack, float f, float f2, float f3, Operation<Void> operation, @Local(argsOnly = true) ItemEntityRenderState itemEntityRenderState, @Local AABB box
    ) {
        TumbleState tumbleState = (TumbleState)itemEntityRenderState;
        if (!tumbleState.daamky$tumbling()) {
            operation.call(matrixStack, f, f2, f3);
        } else {
            float f4 = tumbleState.daamky$tumblePitch() * (float) (Math.PI / 180.0);
            float f5 = (float)box.getZsize();
            if (daamky$isFlat(box)) {
                f5 *= 1.0F + 1.5F * Math.max(itemEntityRenderState.count - 1, 0);
            }

            float f6 = (float)box.getYsize() * Math.abs(Mth.cos(f4)) + f5 * Math.abs(Mth.sin(f4));
            Vec3 vec3d = box.getCenter();
            matrixStack.translate(0.0F, f6 / 2.0F + 0.02F, 0.0F);
            matrixStack.rotate(Axis.YP.rotation(itemEntityRenderState.bobOffset));
            matrixStack.rotate(Axis.XP.rotation(f4));
            matrixStack.translate((float)(-vec3d.x), (float)(-vec3d.y), (float)(-vec3d.z));
        }
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V"))
    private void daamky$skipVanillaSpin(PoseStack matrixStack, Axis axis, float f, Operation<Void> operation, @Local(argsOnly = true) ItemEntityRenderState itemEntityRenderState) {
        if (!((TumbleState)itemEntityRenderState).daamky$tumbling()) {
            operation.call(matrixStack, axis, f);
        }
    }

    @Unique
    private static boolean daamky$isFlat(AABB box) {
        return box.getZsize() <= 0.0625;
    }
}
