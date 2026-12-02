package klodovka.daamky.api.mixin.render;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.TextEvent;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;

@Mixin(StringDecomposer.class)
public class TextVisitFactoryMixin {
    @ModifyArg(
        method = "iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/StringDecomposer;iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
            ordinal = 0
        ),
        index = 0
    )
    private static String daamky$adjustText(String string) {
        TextEvent textEvent = new TextEvent(string);
        Daamky.getEventBus().post(textEvent);
        return textEvent.getText();
    }

    @Inject(method = "iterateFormatted(Lnet/minecraft/network/chat/FormattedText;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z", at = @At("HEAD"), cancellable = true)
    private static void daamky$replaceBrand(FormattedText stringVisitable, Style style, FormattedCharSink characterVisitor, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        Boolean flag = StreamerMode.visitReplacedStyled(stringVisitable, style, characterVisitor);
        if (flag != null) {
            callbackInfoReturnable.setReturnValue(flag);
        }
    }
}
