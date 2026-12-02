package klodovka.daamky.api.mixin.accessor;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface InGameHudAccessor {
    @Accessor("overlayMessageString")
    Component daamky$getOverlayMessage();

    @Accessor("overlayMessageTime")
    int daamky$getOverlayRemaining();
}
