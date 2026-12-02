package klodovka.daamky.api.mixin.render;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;

@Mixin(PlayerTabOverlay.class)
public class PlayerListHudMixin {
    @ModifyVariable(method = "setHeader", at = @At("HEAD"), argsOnly = true)
    private Component daamky$replaceHeader(Component text) {
        return StreamerMode.replaceInText(text);
    }

    @ModifyVariable(method = "setFooter", at = @At("HEAD"), argsOnly = true)
    private Component daamky$replaceFooter(Component text) {
        return StreamerMode.replaceInText(text);
    }
}
