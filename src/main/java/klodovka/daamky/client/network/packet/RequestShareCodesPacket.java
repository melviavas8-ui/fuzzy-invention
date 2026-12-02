package klodovka.daamky.client.network.packet;

import klodovka.daamky.client.network.PacketBuffer;
import klodovka.daamky.client.network.ServerboundPacket;
import klodovka.daamky.client.network.listener.ServerMainPacketListener;

public final class RequestShareCodesPacket implements ServerboundPacket<ServerMainPacketListener> {
    private final int requestId;
    private final String configId;

    public RequestShareCodesPacket(PacketBuffer packetBuffer) {
        this(packetBuffer.readVarInt(), packetBuffer.readString(32));
    }

    @Override
    public void write(PacketBuffer packetBuffer) {
        packetBuffer.writeVarInt(this.requestId);
        packetBuffer.writeString(this.configId, 32);
    }

    public void handle(ServerMainPacketListener serverMainPacketListener) {
        serverMainPacketListener.configs().onRequestShareCodes(this);
    }

    public int getRequestId() {
        return this.requestId;
    }

    public String getConfigId() {
        return this.configId;
    }

    public RequestShareCodesPacket(int i, String string) {
        this.requestId = i;
        this.configId = string;
    }
}
