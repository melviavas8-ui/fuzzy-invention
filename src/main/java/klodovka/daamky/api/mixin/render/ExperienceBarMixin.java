package klodovka.daamky.api.mixin.render;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.hud.Hotbar;

@Mixin(ExperienceBar.class)
public abstract class ExperienceBarMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void daamky$customExperienceBar(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        if (Hotbar.isStatusShown()) {
            callbackInfo.cancel();
        }
    }
}
