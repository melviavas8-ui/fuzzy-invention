package klodovka.daamky.api.mixin.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.movement.NoPush;

@Mixin(Entity.class)
public abstract class NoPushEntityMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void daamky$noMechanismPush(MoverType movementType, Vec3 vec3d, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if ((movementType == MoverType.PISTON || movementType == MoverType.SHULKER_BOX || movementType == MoverType.SHULKER)
            && NoPush.getInstance() != null
            && NoPush.getInstance().isEnabled()
            && NoPush.getInstance().pushes.has("mechanisms")
            && minecraftClient.player == (Object)this) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void daamky$noEntityPush(Entity entity, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("entities") && minecraftClient.player != null) {
            Entity entity2 = (Entity)(Object)this;
            if (entity2 == minecraftClient.player || entity == minecraftClient.player) {
                callbackInfo.cancel();
            }
        }
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true)
    private void daamky$noWaterPush(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("water") && minecraftClient.player == (Object)this) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "onInsideBubbleColumn", at = @At("HEAD"), cancellable = true)
    private void daamky$noBubbleColumnPush(boolean flag, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("bubbles") && minecraftClient.player == (Object)this) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "onAboveBubbleColumn", at = @At("HEAD"), cancellable = true)
    private void daamky$noBubbleColumnSurfacePush(boolean flag, BlockPos blockPos, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("bubbles") && minecraftClient.player == (Object)this) {
            callbackInfo.cancel();
        }
    }
}
