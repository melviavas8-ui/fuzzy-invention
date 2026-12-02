package klodovka.daamky.client.network.listener;

import klodovka.daamky.client.network.packet.AuthResultPacket;

public interface ClientAuthPacketListener extends ClientPacketListener {
    void onAuthResult(AuthResultPacket authResultPacket);
}
