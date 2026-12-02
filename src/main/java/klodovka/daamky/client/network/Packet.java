package klodovka.daamky.client.network;

import klodovka.daamky.client.network.listener.PacketListener;

public interface Packet<H extends PacketListener> {
    void write(PacketBuffer packetBuffer);

    void handle(H value);
}
