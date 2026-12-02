package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.gui.components.CommandSuggestions.SuggestionsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.misc.ClientSpoof;

@Mixin(SuggestionsList.class)
public class SuggestionWindowMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$suppressStart(CallbackInfo callbackInfo) {
        ClientSpoof.setBypassed(true);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void daamky$suppressEnd(CallbackInfo callbackInfo) {
        ClientSpoof.setBypassed(false);
    }
}
