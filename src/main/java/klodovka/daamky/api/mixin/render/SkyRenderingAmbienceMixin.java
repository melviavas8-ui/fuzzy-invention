package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.event.impl.SkyColorEvent;
import klodovka.daamky.client.render.shader.AmbienceRenderer;

@Mixin(SkyRenderer.class)
public abstract class SkyRenderingAmbienceMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void daamky$ambienceSkyColor(ClientLevel clientWorld, float f, Camera camera, SkyRenderState skyRenderState, CallbackInfo callbackInfo) {
        int initialColor = skyRenderState.skyColor != null ? ARGB.colorFromVector3f(skyRenderState.skyColor) : 0;
        SkyColorEvent skyColorEvent = new SkyColorEvent(clientWorld, camera, f, initialColor);
        skyColorEvent.post();
        int finalColor = skyColorEvent.getColor();
        skyRenderState.skyColor = ARGB.vector3fFromRGB24(finalColor);
        AmbienceRenderer.setSkyColor(finalColor, skyRenderState.sunAngle);
    }
}
