package klodovka.daamky.api.mixin.network;

import java.util.UUID;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerSocialManager.class)
public class SocialInteractionsManagerMixin {
    @Inject(method = "isBlocked", at = @At("HEAD"), cancellable = true)
    private void daamky$skipBlockingBlockListFetch(UUID uuid, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        callbackInfoReturnable.setReturnValue(false);
    }
}
