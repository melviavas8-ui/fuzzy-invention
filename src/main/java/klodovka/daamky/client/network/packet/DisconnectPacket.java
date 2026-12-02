package klodovka.daamky.client.network.packet;

import klodovka.daamky.client.network.ClientboundPacket;
import klodovka.daamky.client.network.PacketBuffer;
import klodovka.daamky.client.network.listener.ClientMainPacketListener;

public final class DisconnectPacket implements ClientboundPacket<ClientMainPacketListener> {
    public static final int REASON_MAX = 256;
    private final String reason;

    public DisconnectPacket(String string) {
        this.reason = string;
    }

    public DisconnectPacket(PacketBuffer packetBuffer) {
        this.reason = packetBuffer.readString(256);
    }

    @Override
    public void write(PacketBuffer packetBuffer) {
        packetBuffer.writeString(this.reason, 256);
    }

    public void handle(ClientMainPacketListener clientMainPacketListener) {
        clientMainPacketListener.onDisconnect(this);
    }

    public String getReason() {
        return this.reason;
    }
}
