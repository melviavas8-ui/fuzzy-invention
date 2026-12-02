package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;

@Mixin(SkyRenderer.class)
public abstract class SkyRenderingHazeMixin {
    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true)
    private void daamky$disableSkyHaze(CallbackInfo callbackInfo) {
        Ambience ambience = Ambience.getInstance();
        if (ambience != null && ambience.isEnabled() && ambience.getActiveProfile().atmosphere.isEnabled()) {
            callbackInfo.cancel();
        }
    }
}
