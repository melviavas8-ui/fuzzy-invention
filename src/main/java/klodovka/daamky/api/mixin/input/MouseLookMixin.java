package klodovka.daamky.api.mixin.input;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import klodovka.daamky.client.event.impl.MouseLookEvent;

@Mixin(MouseHandler.class)
public abstract class MouseLookMixin {
    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void daamky$onChangeLookDirection(Args args) {
        double d = args.<Double>get(0);
        double d2 = args.<Double>get(1);
        MouseLookEvent mouseLookEvent = new MouseLookEvent(d, d2);
        mouseLookEvent.post();
        if (mouseLookEvent.isCancelled()) {
            args.set(0, 0.0);
            args.set(1, 0.0);
        } else {
            args.set(0, mouseLookEvent.getDeltaX());
            args.set(1, mouseLookEvent.getDeltaY());
        }
    }
}
