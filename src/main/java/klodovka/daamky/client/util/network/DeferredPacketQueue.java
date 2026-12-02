package klodovka.daamky.client.util.network;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;

public final class DeferredPacketQueue {
    private static final Deque<Packet<?>> QUEUE = new ArrayDeque<>();
    private static volatile boolean deferring;

    private DeferredPacketQueue() {
    }

    public static boolean isDeferring() {
        return deferring;
    }

    public static void setDeferring(boolean flag) {
        deferring = flag;
    }

    public static synchronized void enqueue(Packet<?> packet) {
        QUEUE.add(packet);
    }

    public static synchronized void flush() {
        deferring = false;
        ClientPacketListener clientPlayNetworkHandler = Minecraft.getInstance().getConnection();
        if (clientPlayNetworkHandler == null) {
            QUEUE.clear();
        } else {
            Packet packet;
            while ((packet = QUEUE.poll()) != null) {
                try {
                    packet.handle(clientPlayNetworkHandler);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static synchronized void discard() {
        deferring = false;
        QUEUE.clear();
    }
}
