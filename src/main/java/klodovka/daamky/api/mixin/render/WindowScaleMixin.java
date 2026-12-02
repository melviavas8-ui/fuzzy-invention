package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.render.GuiScale;

@Mixin(Window.class)
public abstract class WindowScaleMixin {
    @Inject(method = "getGuiScaledWidth", at = @At("HEAD"), cancellable = true)
    private void daamky$scaledWidth(CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if (GuiScale.isActive()) {
            callbackInfoReturnable.setReturnValue(GuiScale.getScaledWidthInt());
        }
    }

    @Inject(method = "getGuiScaledHeight", at = @At("HEAD"), cancellable = true)
    private void daamky$scaledHeight(CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if (GuiScale.isActive()) {
            callbackInfoReturnable.setReturnValue(GuiScale.getScaledHeightInt());
        }
    }
}
