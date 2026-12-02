package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.api.mixin.accessor.CameraAccessor;
import klodovka.daamky.client.animation.PerspectiveAnimation;
import klodovka.daamky.client.event.impl.CameraRotationEvent;
import klodovka.daamky.client.feature.impl.misc.FreeCam;
import klodovka.daamky.client.feature.impl.render.CameraTweaks;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Entity entity;
    @Shadow
    private float yRot;
    @Shadow
    private float xRot;
    @Unique
    private float daamky$tickProgress;
    @Unique
    private boolean daamky$rotationApplied;
    @Unique
    private float daamky$cameraDistance = 4.0F;
    @Unique
    private float daamky$desiredDistance = 4.0F;
    @Unique
    private boolean daamky$clippingArc;
    @Unique
    private float daamky$clipDistance = -1.0F;
    @Unique
    private long daamky$clipTime;

    @Shadow
    protected abstract void setRotation(float f, float f2);

    @Shadow
    protected abstract void setPosition(Vec3 vec3d);

    @Shadow
    protected abstract void move(float f, float f2, float f3);

    @Shadow
    private float getMaxZoom(float f) {
        throw new AssertionError();
    }

    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void daamky$onUpdateHead(float f, CallbackInfo callbackInfo) {
        this.daamky$tickProgress = f;
        this.daamky$rotationApplied = false;
    }

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = Shift.AFTER))
    private void daamky$onAfterSetPos(float f, CallbackInfo callbackInfo) {
        this.daamky$applyRotationOverride();
    }

    @Inject(
        method = "alignWithEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(Lnet/minecraft/world/phys/Vec3;)V", ordinal = 0, shift = Shift.AFTER)
    )
    private void daamky$onAfterSetPosVec(float f, CallbackInfo callbackInfo) {
        this.daamky$applyRotationOverride();
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void daamky$cameraTweaksDistance(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (!this.daamky$clippingArc) {
            this.daamky$desiredDistance = f;
        }

        CameraTweaks cameraTweaks = CameraTweaks.getInstance();
        if (cameraTweaks != null && cameraTweaks.isEnabled() && cameraTweaks.disableCollisions.getValue()) {
            if (this.daamky$clippingArc) {
                callbackInfoReturnable.setReturnValue(f);
            } else {
                this.daamky$cameraDistance = cameraTweaks.distance.getValue();
                this.daamky$desiredDistance = this.daamky$cameraDistance;
                callbackInfoReturnable.setReturnValue(this.daamky$cameraDistance);
            }
        }
    }

    @Inject(method = "getMaxZoom", at = @At("RETURN"))
    private void daamky$captureCameraDistance(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        this.daamky$cameraDistance = (Float)callbackInfoReturnable.getReturnValue();
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void daamky$animatePerspective(float f, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.options != null) {
            PerspectiveAnimation perspectiveAnimation = PerspectiveAnimation.INSTANCE;
            CameraType perspective = minecraftClient.options.getCameraType();
            float f2 = perspective.isMirrored() ? this.yRot - 180.0F : this.yRot;
            float f3 = perspective.isMirrored() ? -this.xRot : this.xRot;
            perspectiveAnimation.setCameraRotation(f2, f3);
            perspectiveAnimation.setMaxDistance(this.daamky$desiredDistance);
            if (!perspectiveAnimation.update(perspective)) {
                this.daamky$clipDistance = -1.0F;
                this.daamky$clipTime = 0L;
            } else {
                FreeCam freeCam = FreeCam.getInstance();
                if (freeCam == null || !freeCam.isEnabled()) {
                    if (!(entity instanceof LivingEntity) || !((LivingEntity)entity).isSleeping()) {
                        if (!perspective.isFirstPerson()) {
                            this.move(this.daamky$cameraDistance, 0.0F, 0.0F);
                        }

                        float f4 = f3 - perspectiveAnimation.getYawOffset();
                        CameraMixin cameraMixin;
                        float f5;
                        float f6;
                        if (f4 < -90.0F) {
                            cameraMixin = this;
                            f5 = f2 + 180.0F;
                            f6 = -180.0F - f4;
                        } else {
                            cameraMixin = this;
                            f5 = f2;
                            f6 = f4;
                        }

                        cameraMixin.setRotation(f5, f6);
                        ((CameraAccessor)this).daamky$setThirdPerson(perspectiveAnimation.isThirdPerson());
                        float f7 = perspectiveAnimation.getDistanceFactor() * this.daamky$desiredDistance;
                        if (!(f7 <= 0.05F)) {
                            this.daamky$clippingArc = true;

                            float f8;
                            try {
                                f8 = this.getMaxZoom(f7);
                            } finally {
                                this.daamky$clippingArc = false;
                            }

                            this.move(-this.daamky$smoothClip(f8), 0.0F, 0.0F);
                        }
                    }
                }
            }
        }
    }

    @Unique
    private float daamky$smoothClip(float f) {
        long l = System.currentTimeMillis();
        float f2 = this.daamky$clipTime == 0L ? 0.0F : Math.min((float)(l - this.daamky$clipTime) / 1000.0F, 0.1F);
        this.daamky$clipTime = l;
        if (!(this.daamky$clipDistance < 0.0F) && !(f <= this.daamky$clipDistance)) {
            this.daamky$clipDistance = this.daamky$clipDistance + (f - this.daamky$clipDistance) * (1.0F - (float)Math.exp(-f2 * 14.0F));
            return this.daamky$clipDistance;
        } else {
            this.daamky$clipDistance = f;
            return this.daamky$clipDistance;
        }
    }

    @Unique
    private void daamky$applyRotationOverride() {
        if (!this.daamky$rotationApplied) {
            this.daamky$rotationApplied = true;
            FreeCam freeCam = FreeCam.getInstance();
            if (freeCam != null && freeCam.isEnabled()) {
                this.setPosition(freeCam.getInterpolatedPosition(this.daamky$tickProgress));
                ((CameraAccessor)this).daamky$setThirdPerson(true);
            }

            CameraRotationEvent cameraRotationEvent = new CameraRotationEvent(this.yRot, this.xRot, this.daamky$tickProgress);
            cameraRotationEvent.post();
            this.setRotation(cameraRotationEvent.getYaw(), cameraRotationEvent.getPitch());
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void daamky$freeCamCulling(CameraRenderState cameraState, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        FreeCam freeCam = FreeCam.getInstance();
        if (freeCam != null && freeCam.isEnabled()) {
            cameraState.smartCull = false;
        }
    }
}
