package klodovka.daamky.api.mixin.client;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import com.mojang.blaze3d.platform.FramerateLimitTracker.FramerateThrottleReason;
import net.minecraft.client.Minecraft;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public abstract class InactivityFpsLimiterMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private long latestInputTime;

    @Inject(method = "getThrottleReason", at = @At("HEAD"), cancellable = true)
    private void daamky$limitReason(CallbackInfoReturnable<FramerateThrottleReason> callbackInfoReturnable) {
        Object object = this.minecraft.options.inactivityFpsLimit().get();
        String string = ((StringRepresentable)object).getSerializedName();
        if (string.equals("never")) {
            callbackInfoReturnable.setReturnValue(FramerateThrottleReason.NONE);
        } else if (this.minecraft.getWindow().isIconified()) {
            callbackInfoReturnable.setReturnValue(FramerateThrottleReason.WINDOW_ICONIFIED);
        } else {
            if (string.equals("afk")) {
                long l = Util.getMillis() - this.latestInputTime;
                if (l > 600000L) {
                    callbackInfoReturnable.setReturnValue(FramerateThrottleReason.LONG_AFK);
                    return;
                }

                if (l > 60000L) {
                    callbackInfoReturnable.setReturnValue(FramerateThrottleReason.SHORT_AFK);
                    return;
                }
            }

            callbackInfoReturnable.setReturnValue(FramerateThrottleReason.NONE);
        }
    }
}
