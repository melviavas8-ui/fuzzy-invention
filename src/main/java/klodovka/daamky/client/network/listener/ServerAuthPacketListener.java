package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.AuthRequestPacket;

public interface ServerAuthPacketListener extends ServerPacketListener {
    void onAuthRequest(AuthRequestPacket authRequestPacket);
}
