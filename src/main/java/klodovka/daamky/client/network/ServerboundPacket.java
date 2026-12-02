package klodovka.daamky.client.network;

import klodovka.daamky.client.network.listener.ServerPacketListener;

public interface ServerboundPacket<H extends ServerPacketListener> extends Packet<H> {
}
