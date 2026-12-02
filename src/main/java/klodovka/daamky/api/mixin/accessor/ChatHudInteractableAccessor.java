package klodovka.daamky.api.mixin.accessor;

import org.joml.Vector2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net/minecraft/client/gui/components/ChatComponent$DrawingFocusedGraphicsAccess")
public interface ChatHudInteractableAccessor {
    @Accessor("localMousePos")
    Vector2f daamky$getUntransformedOffset();
}
