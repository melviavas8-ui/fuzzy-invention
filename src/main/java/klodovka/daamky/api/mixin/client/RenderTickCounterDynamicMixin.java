package klodovka.daamky.api.mixin.client;

import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.Daamky;

@Mixin(Timer.class)
public class RenderTickCounterDynamicMixin {
    @Shadow
    private float deltaTicks;
    @Shadow
    private float deltaTickResidual;
    @Shadow
    private long lastMs;
    @Shadow
    @Final
    private float msPerTick;
    @Shadow
    @Final
    private FloatUnaryOperator targetMsptProvider;

    @Inject(method = "advanceGameTime(J)I", at = @At("HEAD"), cancellable = true)
    private void daamky$applyGameSpeed(long l, CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if (Daamky.guiScale != 1.0F) {
            this.deltaTicks = (float)(l - this.lastMs) / this.targetMsptProvider.apply(this.msPerTick) * Daamky.guiScale;
            this.lastMs = l;
            this.deltaTickResidual = this.deltaTickResidual + this.deltaTicks;
            int i = (int)this.deltaTickResidual;
            this.deltaTickResidual -= i;
            callbackInfoReturnable.setReturnValue(i);
        }
    }
}
