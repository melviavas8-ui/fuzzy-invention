package klodovka.daamky.client.network;

import klodovka.daamky.client.network.listener.ClientPacketListener;

public interface ClientboundPacket<H extends ClientPacketListener> extends Packet<H> {
}
