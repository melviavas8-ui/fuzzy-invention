package klodovka.daamky.api.mixin.text;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.misc.ClientSpoof;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;

@Mixin(MutableComponent.class)
public class MutableTextMixin {
    @Inject(method = "getVisualOrderText", at = @At("HEAD"), cancellable = true)
    private void daamky$replaceBrandOrdered(CallbackInfoReturnable<FormattedCharSequence> callbackInfoReturnable) {
        FormattedCharSequence orderedText = StreamerMode.replaceOrderedText((MutableComponent)(Object)this, "ordered");
        if (orderedText == null) {
            orderedText = ClientSpoof.replaceNamesOrdered((MutableComponent)(Object)this);
        }

        if (orderedText != null) {
            callbackInfoReturnable.setReturnValue(orderedText);
        }
    }
}
