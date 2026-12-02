package klodovka.daamky.api.mixin.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerEntityMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void daamky$replaceSkin(CallbackInfoReturnable<PlayerSkin> callbackInfoReturnable) {
        PlayerSkin skinTextures = StreamerMode.getReplacementSkin((AbstractClientPlayer)(Object)this);
        if (skinTextures != null) {
            callbackInfoReturnable.setReturnValue(skinTextures);
        }
    }
}
