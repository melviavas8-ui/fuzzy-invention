package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.HandshakePacket;

public interface ServerHandshakePacketListener extends ServerPacketListener {
    void onHandshake(HandshakePacket handshakePacket);
}
