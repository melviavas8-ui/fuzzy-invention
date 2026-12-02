package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(MobEffectFogEnvironment.class)
public abstract class StatusEffectFogMixin {
    @Inject(method = "isApplicable", at = @At("HEAD"), cancellable = true)
    private void daamky$skipBadEffectFog(FogType cameraSubmersionType, Entity entity, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (Removals.isRemoved("bad_effects")) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}
