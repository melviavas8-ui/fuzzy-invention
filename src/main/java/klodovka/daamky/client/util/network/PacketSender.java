package klodovka.daamky.client.util.network;

import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.protocol.Packet;
import klodovka.daamky.api.mixin.accessor.ClientPlayerInteractionManagerAccessor;
import klodovka.daamky.client.util.IMinecraft;

public class PacketSender {
    public static void sendSilent(Packet<?> packet) {
        IMinecraft.mc.getConnection().getConnection().send(packet, null);
    }

    public static void sendSequenced(PredictiveAction sequencedPacketCreator) {
        ((ClientPlayerInteractionManagerAccessor)IMinecraft.mc.gameMode).invokeSendSequencedPacket(IMinecraft.mc.level, sequencedPacketCreator);
    }
}
