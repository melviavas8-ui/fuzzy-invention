package klodovka.daamky.api.mixin.client;

import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.SyncedOptionsEvent;

@Mixin(Options.class)
public abstract class GameOptionsMixin {
    @Inject(method = "lambda$new$11", at = @At("HEAD"), cancellable = true)
    private static void daamky$neverTooltip(InactivityFpsLimit inactivityFpsLimit, CallbackInfoReturnable<Tooltip> callbackInfoReturnable) {
        if (inactivityFpsLimit.getSerializedName().equals("never")) {
            callbackInfoReturnable.setReturnValue(Tooltip.create(Component.translatable("options.inactivityFpsLimit.never.tooltip")));
        }
    }

    @Inject(method = "buildPlayerInformation", at = @At("RETURN"), cancellable = true)
    private void daamky$spoofClientOptions(CallbackInfoReturnable<ClientInformation> callbackInfoReturnable) {
        SyncedOptionsEvent syncedOptionsEvent = new SyncedOptionsEvent((ClientInformation)callbackInfoReturnable.getReturnValue());
        syncedOptionsEvent.post();
        callbackInfoReturnable.setReturnValue(syncedOptionsEvent.toOptions());
    }
}
