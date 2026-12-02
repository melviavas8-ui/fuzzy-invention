package klodovka.daamky.api.mixin.network;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.script.ScriptManager;

@Mixin(targets = "net/minecraft/network/PacketProcessor$ListenerAndPacket")
public abstract class PacketApplyBatcherEntryMixin {
    @Shadow
    @Final
    private PacketListener listener;
    @Shadow
    @Final
    private Packet<?> packet;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void daamky$scriptPacket(CallbackInfo callbackInfo) {
        ScriptManager scriptManager = Daamky.getInstance().getScriptManager();
        if (scriptManager != null && Minecraft.getInstance().isSameThread()) {
            if (this.packet instanceof ClientboundBundlePacket bundleS2CPacket) {
                ArrayList arrayList = new ArrayList();
                boolean flag = false;

                for (Packet packet2 : bundleS2CPacket.subPackets()) {
                    if (scriptManager.handleIncomingPacket(packet2)) {
                        flag = true;
                    } else {
                        arrayList.add(packet2);
                    }
                }

                if (flag) {
                    callbackInfo.cancel();
                    if (this.listener instanceof ClientGamePacketListener clientPlayPacketListener && this.listener.shouldHandleMessage(this.packet)) {
                        try {
                            new ClientboundBundlePacket(arrayList).handle(clientPlayPacketListener);
                        } catch (Exception exception) {
                            this.listener.onPacketError(this.packet, exception);
                        }
                    }
                }
            } else {
                if (scriptManager.handleIncomingPacket(this.packet)) {
                    callbackInfo.cancel();
                }
            }
        }
    }
}
