package klodovka.daamky.api.mixin.accessor;

import java.util.List;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatComponent.class)
public interface ChatHudAccessor {
    @Accessor("trimmedMessages")
    List<Line> daamky$getVisibleMessages();

    @Accessor("chatScrollbarPos")
    int daamky$getScrolledLines();
}
