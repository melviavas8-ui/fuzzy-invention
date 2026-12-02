package klodovka.daamky.api.mixin.text;

import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;

@Mixin(ComponentRenderUtils.class)
public class ChatMessagesMixin {
    @ModifyVariable(method = "wrapComponents", at = @At("HEAD"), argsOnly = true, index = 0)
    private static FormattedText daamky$replaceChatText(FormattedText stringVisitable) {
        return StreamerMode.replaceInVisitable(stringVisitable);
    }
}
