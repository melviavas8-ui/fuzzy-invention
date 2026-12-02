package klodovka.daamky.api.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.SprintResetEvent;
import klodovka.daamky.client.feature.impl.movement.NoPush;
import klodovka.daamky.client.feature.impl.movement.NoSlow;
import klodovka.daamky.client.feature.impl.movement.Sprint;

@Mixin(Player.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "hasEnoughFoodToDoExhaustiveManoeuvres", at = @At("RETURN"), cancellable = true)
    private void daamky$allowSprintInHungry(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (!(Boolean)callbackInfoReturnable.getReturnValue() && Minecraft.getInstance().player == (Object)this) {
            SprintResetEvent sprintResetEvent = new SprintResetEvent(SprintResetEvent.Reason.HUNGER);
            sprintResetEvent.post();
            if (sprintResetEvent.isCancelled()) {
                callbackInfoReturnable.setReturnValue(true);
            }
        }
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true)
    private void daamky$noWaterPush(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (NoPush.getInstance() != null
            && NoPush.getInstance().isEnabled()
            && NoPush.getInstance().pushes.has("water")
            && Minecraft.getInstance().player == (Object)this) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "isStayingOnGroundSurface", at = @At("HEAD"), cancellable = true)
    private void daamky$allowFallWhileSneaking(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (Minecraft.getInstance().player == (Object)this) {
            NoSlow noSlow = NoSlow.getInstance();
            if (noSlow != null && noSlow.shouldAllowFall()) {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }

    @Redirect(method = "causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 daamky$keepVelocityOnAttack(Vec3 vec3d, double d, double d2, double d3) {
        if (Minecraft.getInstance().player != (Object)this) {
            return vec3d.multiply(d, d2, d3);
        } else {
            SprintResetEvent sprintResetEvent = new SprintResetEvent(SprintResetEvent.Reason.ATTACK);
            sprintResetEvent.post();
            if (sprintResetEvent.isCancelled()) {
                Sprint sprint = Sprint.getInstance();
                return sprint != null && sprint.isEnabled() && sprint.isGrimMode() ? vec3d.multiply(d, d2, d3) : vec3d;
            } else {
                return vec3d.multiply(d, d2, d3);
            }
        }
    }

    @Redirect(method = "causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"))
    private void daamky$keepSprintingOnAttack(Player playerEntity, boolean flag) {
        if (Minecraft.getInstance().player != playerEntity) {
            playerEntity.setSprinting(flag);
        } else {
            SprintResetEvent sprintResetEvent = new SprintResetEvent(SprintResetEvent.Reason.ATTACK);
            sprintResetEvent.post();
            if (!sprintResetEvent.isCancelled()) {
                playerEntity.setSprinting(flag);
            }
        }
    }
}
