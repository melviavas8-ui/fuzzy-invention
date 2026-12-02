package klodovka.daamky.api.mixin.network;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(ClientPacketListener.class)
public abstract class RemovalsClientPlayNetworkHandlerMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true)
    private void daamky$removeTotemAnimation(ClientboundEntityEventPacket entityStatusS2CPacket, CallbackInfo callbackInfo) {
        if (entityStatusS2CPacket.getEventId() == 35 && Removals.isRemoved("totem_anim")) {
            callbackInfo.cancel();
        }
    }
}
