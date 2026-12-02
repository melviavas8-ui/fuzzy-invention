package klodovka.daamky.client.util.compat;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;

public final class LegacySwingOrderFix {
    private static boolean sendingSwing;
    private static boolean swingSent;
    private static long swingTimeNanos;

    private LegacySwingOrderFix() {
    }

    public static boolean shouldSwingFirst(Packet<?> packet) {
        if (!sendingSwing && packet instanceof ServerboundAttackPacket) {
            return ProtocolUtil.isLegacyServer();
        } else {
            return false;
        }
    }

    public static Packet<?> createSwingPacket() {
        sendingSwing = true;
        return ServerboundPunchPacket.INSTANCE;
    }

    public static void onSwingSent() {
        sendingSwing = false;
        swingSent = true;
        swingTimeNanos = System.nanoTime();
    }

    public static boolean isDuplicateSwing(Packet<?> packet) {
        if (swingSent && !sendingSwing && packet instanceof ServerboundPunchPacket) {
            swingSent = false;
            return System.nanoTime() - swingTimeNanos < 20000000L;
        } else {
            return false;
        }
    }
}
