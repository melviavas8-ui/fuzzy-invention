package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.FullBright;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
    @Inject(method = "calculateDarknessScale", at = @At("HEAD"), cancellable = true)
    private void daamky$removeDarknessLightmap(LivingEntity livingEntity, float f, float f2, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (Removals.isRemoved("bad_effects")) {
            callbackInfoReturnable.setReturnValue(0.0F);
        }
    }

    @Redirect(
        method = "extract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getEffectBlendFactor(Lnet/minecraft/core/Holder;F)F"
        )
    )
    private float daamky$removeDarknessScale(LocalPlayer clientPlayerEntity, Holder<MobEffect> registryEntry, float f) {
        return Removals.isRemoved("bad_effects") ? 0.0F : clientPlayerEntity.getEffectBlendFactor(registryEntry, f);
    }

    @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"))
    private float daamky$fullBrightGamma(float f) {
        return FullBright.isGamma() ? 10.0F : f;
    }

    @ModifyExpressionValue(
        method = "extract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z",
            ordinal = 0
        )
    )
    private boolean daamky$fullBrightNightVision(boolean flag) {
        return flag || FullBright.isNightVision();
    }
}
