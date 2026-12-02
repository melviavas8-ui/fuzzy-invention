package klodovka.daamky.api.mixin.client;

import java.util.Arrays;
import net.minecraft.client.InactivityFpsLimit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InactivityFpsLimit.class)
public abstract class InactivityFpsLimitMixin {
    @Shadow
    @Final
    @Mutable
    private static InactivityFpsLimit[] $VALUES;

    @Invoker("<init>")
    private static InactivityFpsLimit daamky$new(String string, int i, String string2, String string3) {
        throw new AssertionError();
    }

    @Inject(
        method = "<clinit>",
        at = @At(
            value = "FIELD",
            opcode = 179,
            target = "Lnet/minecraft/client/InactivityFpsLimit;$VALUES:[Lnet/minecraft/client/InactivityFpsLimit;",
            shift = Shift.AFTER
        )
    )
    private static void daamky$addNever(CallbackInfo callbackInfo) {
        InactivityFpsLimit inactivityFpsLimit = daamky$new("NEVER", $VALUES.length, "never", "options.inactivityFpsLimit.never");
        InactivityFpsLimit[] inactivityFpsLimits = Arrays.copyOf($VALUES, $VALUES.length + 1);
        inactivityFpsLimits[$VALUES.length] = inactivityFpsLimit;
        $VALUES = inactivityFpsLimits;
    }
}
