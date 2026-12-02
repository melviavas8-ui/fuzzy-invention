package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;

@Mixin(ClientLevel.class)
public abstract class ClientWeatherMixin {
    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void daamky$forcedPrecipitation(BlockPos blockPos, CallbackInfoReturnable<Precipitation> callbackInfoReturnable) {
        Ambience ambience = Ambience.getInstance();
        if (ambience != null) {
            Precipitation precipitation = ambience.getPrecipitation();
            if (precipitation != null) {
                callbackInfoReturnable.setReturnValue(precipitation);
            }
        }
    }

    @WrapOperation(
        method = "tickWeatherEffects",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")
    )
    private void daamky$shaderRainSplashes(
        ClientLevel clientWorld, ParticleOptions particleEffect, double d, double d2, double d3, double d4, double d5, double d6, Operation<Void> operation
    ) {
        Ambience ambience = Ambience.getInstance();
        if (particleEffect != ParticleTypes.RAIN || ambience == null || !ambience.isWeatherEnabled()) {
            operation.call(clientWorld, particleEffect, d, d2, d3, d4, d5, d6);
        }
    }
}
