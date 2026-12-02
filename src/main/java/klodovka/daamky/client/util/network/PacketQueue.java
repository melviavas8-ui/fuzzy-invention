package klodovka.daamky.client.util.network;

import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;
import net.minecraft.network.protocol.Packet;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.util.IMinecraft;

public final class PacketQueue implements IMinecraft {
    private static final Deque<Runnable> TASKS = new ConcurrentLinkedDeque<>();
    private static final Deque<Runnable> DELAYED_TASKS = new ConcurrentLinkedDeque<>();

    public PacketQueue() {
        Daamky.getEventBus().subscribeStatic(PacketQueue.class);
    }

    public static void sendPacket(Packet<?> packet) {
        TASKS.add(() -> mc.player.connection.send(packet));
    }

    public static void queue(Runnable runnable) {
        TASKS.add(runnable);
    }

    public static void queueDelayed(Runnable runnable) {
        DELAYED_TASKS.add(runnable);
    }

    public static boolean hasDelayed() {
        return !DELAYED_TASKS.isEmpty();
    }

    public static void flush() {
        if (!TASKS.isEmpty() || !DELAYED_TASKS.isEmpty()) {
            if (mc.player != null && mc.player.connection != null) {
                Runnable runnable;
                while ((runnable = TASKS.poll()) != null) {
                    runnable.run();
                }

                Runnable runnable2 = DELAYED_TASKS.poll();
                if (runnable2 != null) {
                    runnable2.run();
                }
            } else {
                TASKS.clear();
                DELAYED_TASKS.clear();
            }
        }
    }
}
