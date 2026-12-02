package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.FogColorEvent;
import klodovka.daamky.client.event.impl.FogDistanceEvent;
import klodovka.daamky.client.render.shader.AmbienceRenderer;

@Mixin(AtmosphericFogEnvironment.class)
public abstract class AtmosphericFogModifierMixin {
    @Inject(method = "getBaseColor", at = @At("RETURN"), cancellable = true)
    private void daamky$ambienceFogColor(ClientLevel clientWorld, Camera camera, int i, float f, CallbackInfoReturnable<org.joml.Vector3fc> callbackInfoReturnable) {
        FogColorEvent fogColorEvent = new FogColorEvent(clientWorld, camera, i, f, net.minecraft.util.ARGB.colorFromVector3f(callbackInfoReturnable.getReturnValue()));
        fogColorEvent.post();
        callbackInfoReturnable.setReturnValue(net.minecraft.util.ARGB.vector3fFromRGB24(fogColorEvent.getColor()));
        AmbienceRenderer.setHorizonColor(fogColorEvent.getColor());
    }

}
