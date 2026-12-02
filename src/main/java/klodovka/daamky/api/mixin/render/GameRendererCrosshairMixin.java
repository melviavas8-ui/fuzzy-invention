package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.util.player.ServerRotationTracker;

@Mixin(Minecraft.class)
public abstract class GameRendererCrosshairMixin {
    @Inject(method = "pick", at = @At("HEAD"))
    private void daamky$crosshairTraceStart(float f, CallbackInfo callbackInfo) {
        ServerRotationTracker.enable();
    }

    @Inject(method = "pick", at = @At("RETURN"))
    private void daamky$crosshairTraceEnd(float f, CallbackInfo callbackInfo) {
        ServerRotationTracker.disable();
    }
}
