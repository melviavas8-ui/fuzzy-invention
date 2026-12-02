package klodovka.daamky.api.mixin.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.api.duck.TransparentSmoothHolder;
import klodovka.daamky.client.event.impl.JumpEvent;
import klodovka.daamky.client.event.impl.UsingItemChangeEvent;
import klodovka.daamky.client.feature.impl.misc.Test;
import klodovka.daamky.client.feature.impl.movement.Speed;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.feature.impl.render.hand.HandOffset;
import klodovka.daamky.client.util.IMinecraft;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements TransparentSmoothHolder {
    @Unique
    private float daamky$transparentSmooth = -1.0F;
    @Unique
    private boolean daamky$wasUsingItem = false;

    @Shadow
    public abstract boolean isUsingItem();

    @Override
    public float daamky$transparentSmooth() {
        return this.daamky$transparentSmooth;
    }

    @Override
    public void daamky$setTransparentSmooth(float f) {
        this.daamky$transparentSmooth = f;
    }

    @Inject(method = "hasEffect", at = @At("HEAD"), cancellable = true)
    private void daamky$removeBadEffects(Holder<MobEffect> registryEntry, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if ((Object)this instanceof Player) {
            if (registryEntry == MobEffects.WITHER && Removals.isRemoved("black_hearts")) {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void daamky$onJump(CallbackInfo callbackInfo) {
        if ((Object)this == Minecraft.getInstance().player) {
            JumpEvent jumpEvent = new JumpEvent();
            jumpEvent.post();
            if (jumpEvent.isCancelled()) {
                callbackInfo.cancel();
            }
        }
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void daamky$speedTravelPost(Vec3 vec3d, CallbackInfo callbackInfo) {
        if ((Object)this == IMinecraft.mc.player) {
            Speed.stopFallFlyingIfNeeded();
        }
    }

    @Inject(method = "getJumpPower()F", at = @At("RETURN"), cancellable = true)
    private void daamky$jumpStrength(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if ((Object)this == Minecraft.getInstance().player) {
            Test.getInstance();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void daamky$trackItemUsage(CallbackInfo callbackInfo) {
        boolean flag = this.isUsingItem();
        if (flag != this.daamky$wasUsingItem) {
            this.daamky$wasUsingItem = flag;
            new UsingItemChangeEvent((LivingEntity)(Object)this, flag).post();
        }
    }

    @Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true)
    private void daamky$swingDuration(CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if ((Object)this == Minecraft.getInstance().player) {
            HandOffset handOffset = HandOffset.getInstance();
            if (handOffset != null) {
                callbackInfoReturnable.setReturnValue(handOffset.adjustSwingDuration(((LivingEntity)(Object)this).getMainHandItem(), (Integer)callbackInfoReturnable.getReturnValue()));
            }
        }
    }
}
