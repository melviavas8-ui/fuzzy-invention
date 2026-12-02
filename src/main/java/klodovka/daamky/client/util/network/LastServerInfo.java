package klodovka.daamky.client.util.network;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class LastServerInfo {
    private static ServerAddress address;
    private static ServerData serverInfo;

    private LastServerInfo() {
    }

    public static void set(ServerAddress serverAddress, ServerData serverInfo2) {
        if (serverAddress != null && serverInfo2 != null) {
            address = serverAddress;
            serverInfo = serverInfo2;
        }
    }

    public static ServerAddress getAddress() {
        return address;
    }

    public static ServerData getServerInfo() {
        return serverInfo;
    }

    public static boolean isPresent() {
        return address != null && serverInfo != null;
    }
}
