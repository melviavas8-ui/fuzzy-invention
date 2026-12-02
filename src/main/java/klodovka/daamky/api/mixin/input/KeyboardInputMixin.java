package klodovka.daamky.api.mixin.input;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import klodovka.daamky.client.event.impl.MoveInputEvent;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    @Unique
    private MoveInputEvent daamky$event;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/KeyboardInput;calculateImpulse(ZZ)F", ordinal = 0))
    private float daamky$forwardAxis(boolean flag, boolean flag2) {
        float f = inputAxis(flag, flag2);
        float f2 = inputAxis(this.keyPresses.left(), this.keyPresses.right());
        this.moveVector = new Vec2(f2, f);
        this.daamky$event = new MoveInputEvent(f, f2, this.keyPresses.jump(), this.keyPresses.shift(), 0.3);
        this.daamky$event.post();
        if (this.daamky$event.isCancelled()) {
            this.keyPresses = new Input(false, false, false, false, false, false, this.keyPresses.sprint());
            return 0.0F;
        } else {
            float f3 = Mth.clamp(this.daamky$event.getForward(), -1.0F, 1.0F);
            float f4 = Mth.clamp(this.daamky$event.getStrafe(), -1.0F, 1.0F);
            this.keyPresses = new Input(
                f3 > 0.0F, f3 < 0.0F, f4 > 0.0F, f4 < 0.0F, this.daamky$event.isJump(), this.daamky$event.isSneak(), this.keyPresses.sprint()
            );
            return f3;
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/KeyboardInput;calculateImpulse(ZZ)F", ordinal = 1))
    private float daamky$strafeAxis(boolean flag, boolean flag2) {
        return this.daamky$event.isCancelled() ? 0.0F : Mth.clamp(this.daamky$event.getStrafe(), -1.0F, 1.0F);
    }

    private static float inputAxis(boolean flag, boolean flag2) {
        if (flag == flag2) {
            return 0.0F;
        } else {
            return flag ? 1.0F : -1.0F;
        }
    }
}
