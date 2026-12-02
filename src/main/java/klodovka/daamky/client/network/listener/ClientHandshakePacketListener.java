package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.HandshakeResultPacket;

public interface ClientHandshakePacketListener extends ClientPacketListener {
    void onHandshakeResult(HandshakeResultPacket handshakeResultPacket);
}
