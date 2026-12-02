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

@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherRenderingMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void daamky$shaderPrecipitation(ClientLevel world, float f, Vec3 vec3d, WeatherRenderState weatherRenderState, CallbackInfo callbackInfo) {
        Ambience ambience = Ambience.getInstance();
        if (ambience != null && ambience.isWeatherEnabled()) {
            callbackInfo.cancel();
        }
    }

}
