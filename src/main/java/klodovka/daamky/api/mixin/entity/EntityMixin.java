package klodovka.daamky.api.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.EntityBoundingBoxEvent;
import klodovka.daamky.client.event.impl.SlimeBounceEvent;
import klodovka.daamky.client.event.impl.TargetingMarginEvent;
import klodovka.daamky.client.feature.component.FreeLookComponent;
import klodovka.daamky.client.util.player.ServerRotationTracker;
import klodovka.daamky.client.feature.component.WindowClickTrackerComponent;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.player.BubbleColumnUtil;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Shadow
    private AABB bb;

    @Inject(method = "move", at = @At("TAIL"))
    private void daamky$legacyBubbleColumns(MoverType movementType, Vec3 vec3d, CallbackInfo callbackInfo) {
        Entity entity = (Entity)(Object)this;
        if (entity == Minecraft.getInstance().player && ProtocolUtil.isLegacyServer()) {
            BubbleColumnUtil.applyBubbleColumns(entity);
        }
    }


    @ModifyReturnValue(method = "getBoundingBox", at = @At("RETURN"))
    private AABB daamky$controlBoundingBox(AABB box) {
        if (!Daamky.getEventBus().hasListeners(EntityBoundingBoxEvent.class)) {
            return box;
        }

        Entity entity = (Entity)(Object)this;
        Level world = entity.level();
        return world != null && world.isClientSide() ? EntityBoundingBoxEvent.fire(box, entity) : box;
    }

    @Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true)
    private void daamky$onTargetingMargin(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        TargetingMarginEvent targetingMarginEvent = new TargetingMarginEvent((Entity)(Object)this, callbackInfoReturnable.getReturnValueF());
        targetingMarginEvent.post();
        callbackInfoReturnable.setReturnValue(targetingMarginEvent.getMargin());
    }

    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void daamky$removePlayerGlow(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if ((Object)this instanceof Player && Removals.isRemoved("player_glow")) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "setYRot", at = @At("HEAD"), cancellable = true)
    private void daamky$preventYawInContainer(float f, CallbackInfo callbackInfo) {
        if ((Object)this == Minecraft.getInstance().player && WindowClickTrackerComponent.getInstance().isInteracting()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "setXRot", at = @At("HEAD"), cancellable = true)
    private void daamky$preventPitchInContainer(float f, CallbackInfo callbackInfo) {
        if ((Object)this == Minecraft.getInstance().player && WindowClickTrackerComponent.getInstance().isInteracting()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "getViewXRot", at = @At("HEAD"), cancellable = true)
    private void daamky$cameraRenderPitch(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (ServerRotationTracker.isActive() && Minecraft.getInstance().player == (Object)this) {
            callbackInfoReturnable.setReturnValue(ServerRotationTracker.getServerPitch());
        } else if (!FreeLookComponent.isInCrosshairRaytrace()) {
            if (FreeLookComponent.isActive() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                callbackInfoReturnable.setReturnValue(FreeLookComponent.getPitch());
            }
        }
    }

    @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true)
    private void daamky$cameraRenderYaw(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (ServerRotationTracker.isActive() && Minecraft.getInstance().player == (Object)this) {
            callbackInfoReturnable.setReturnValue(ServerRotationTracker.getServerYaw());
        } else if (!FreeLookComponent.isInCrosshairRaytrace()) {
            if (FreeLookComponent.isActive() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                callbackInfoReturnable.setReturnValue(FreeLookComponent.getYaw());
            }
        }
    }

    @Inject(method = "isSuppressingBounce", at = @At("HEAD"), cancellable = true)
    private void daamky$slimeUnbounce(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if ((Object)this == Minecraft.getInstance().player) {
            SlimeBounceEvent slimeBounceEvent = new SlimeBounceEvent();
            slimeBounceEvent.post();
            if (slimeBounceEvent.isCancelled()) {
                callbackInfoReturnable.setReturnValue(true);
            }
        }
    }
}
