package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.AspectRatio;
import klodovka.daamky.client.feature.impl.render.CameraTweaks;
import klodovka.daamky.client.feature.impl.render.FullBright;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;
import klodovka.daamky.client.render.MotionBlurRenderer;
import klodovka.daamky.client.render.RenderHooks;
import klodovka.daamky.client.render.shader.AmbienceRenderer;
import klodovka.daamky.client.render.shader.ShaderSkyRenderer;
import klodovka.daamky.client.render.world.FoliageSwayManager;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @org.spongepowered.asm.mixin.Unique
    private float daamky$legacyFov(Camera camera, float partialTicks, boolean worldFov) {
        return worldFov ? camera.getFov() : ((GameRenderer)(Object)this).gameRenderState().levelRenderState.cameraRenderState.hudFov;
    }
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void daamky$updateBlurBeforeGui(CallbackInfo callbackInfo) {
        RenderHooks.flushFrame();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void daamky$resetRenderState(CallbackInfo callbackInfo) {
        RenderHooks.reset();
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void daamky$removeHurtCamera(CameraRenderState cameraState, PoseStack matrixStack, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("shake")) {
            callbackInfo.cancel();
        }
    }

    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F"))
    private float daamky$removeNauseaRender(float value) {
        return Removals.isRemoved("bad_effects") ? 0.0F : value;
    }

    @ModifyArg(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"
        )
    )
    private Matrix4f daamky$ambienceCaptureProjection(Matrix4f matrix4f) {
        AmbienceRenderer.setSkyParams(matrix4f.m00(), matrix4f.m11());
        MotionBlurRenderer.INSTANCE.setProjection(matrix4f);
        ShaderSkyRenderer.setProjectionMatrix(matrix4f);
        return matrix4f;
    }

    @Inject(
        method = "render3dHud",
        at = @At("HEAD")
    )
    private void daamky$ambiencePostFx(CallbackInfo callbackInfo) {
        AmbienceRenderer.INSTANCE.renderPostEffects((GameRenderer)(Object)this);
    }

    @Inject(
        method = "render3dHud",
        at = @At("HEAD")
    )
    private void daamky$motionBlur(CallbackInfo callbackInfo) {
        MotionBlurRenderer.INSTANCE.render((GameRenderer)(Object)this);
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void daamky$ambienceWorldPhaseBegin(CallbackInfo callbackInfo) {
        Ambience.setWorldPhase(true);
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void daamky$foliageWind(CallbackInfo callbackInfo) {
        FoliageSwayManager.INSTANCE.update();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void daamky$ambienceWorldPhaseEnd(CallbackInfo callbackInfo) {
        Ambience.setWorldPhase(false);
    }

    @Inject(method = "nightVisionScale", at = @At("HEAD"), cancellable = true)
    private static void daamky$fullBrightNightVisionStrength(LivingEntity livingEntity, float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (FullBright.isNightVision()) {
            callbackInfoReturnable.setReturnValue(1.0F);
        }
    }

}
