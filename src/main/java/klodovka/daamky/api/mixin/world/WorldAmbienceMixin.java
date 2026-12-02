package klodovka.daamky.api.mixin.world;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.WeatherEvent;
import klodovka.daamky.client.event.impl.WorldTimeEvent;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;

@Mixin(Level.class)
public abstract class WorldAmbienceMixin {
    @Inject(method = {"getDefaultClockTime", "getOverworldClockTime"}, at = @At("RETURN"), cancellable = true)
    private void daamky$ambienceTime(CallbackInfoReturnable<Long> callbackInfoReturnable) {
        if ((Object)this instanceof ClientLevel) {
            WorldTimeEvent worldTimeEvent = new WorldTimeEvent((Level)(Object)this, (Long)callbackInfoReturnable.getReturnValue());
            worldTimeEvent.post();
            callbackInfoReturnable.setReturnValue(worldTimeEvent.getTime());
        }
    }

    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void daamky$ambienceRain(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if ((Object)this instanceof ClientLevel) {
            WeatherEvent weatherEvent = new WeatherEvent((Level)(Object)this, WeatherEvent.Type.RAIN, (Float)callbackInfoReturnable.getReturnValue());
            weatherEvent.post();
            callbackInfoReturnable.setReturnValue(weatherEvent.getGradient());
        }
    }

    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
    private void daamky$ambienceThunder(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if ((Object)this instanceof ClientLevel) {
            WeatherEvent weatherEvent = new WeatherEvent((Level)(Object)this, WeatherEvent.Type.THUNDER, (Float)callbackInfoReturnable.getReturnValue());
            weatherEvent.post();
            callbackInfoReturnable.setReturnValue(weatherEvent.getGradient());
        }
    }

    @Inject(method = "precipitationAt", at = @At("HEAD"), cancellable = true)
    private void daamky$forceSnow(BlockPos blockPos, CallbackInfoReturnable<Precipitation> callbackInfoReturnable) {
        if ((Object)this instanceof ClientLevel) {
            Ambience ambience = Ambience.getInstance();
            if (ambience != null && ambience.isSnowing()) {
                callbackInfoReturnable.setReturnValue(Precipitation.SNOW);
            }
        }
    }
}
