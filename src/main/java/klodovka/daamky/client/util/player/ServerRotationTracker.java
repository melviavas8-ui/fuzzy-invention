package klodovka.daamky.client.util.player;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public final class ServerRotationTracker {
    private static float serverYaw;
    private static float serverPitch;
    private static boolean hasRotation;
    private static boolean active;

    private ServerRotationTracker() {
    }

    public static void onPacketSend(Packet<?> packet) {
        if (packet instanceof ServerboundMovePlayerPacket playerMoveC2SPacket && playerMoveC2SPacket.hasRotation()) {
            serverYaw = playerMoveC2SPacket.getYRot(serverYaw);
            serverPitch = playerMoveC2SPacket.getXRot(serverPitch);
            hasRotation = true;
        }
    }

    public static void onPacketReceive(Packet<?> packet) {
        if (packet instanceof ClientboundPlayerPositionPacket playerPositionLookS2CPacket) {
            serverYaw = playerPositionLookS2CPacket.change().yRot();
            serverPitch = playerPositionLookS2CPacket.change().xRot();
            hasRotation = true;
        }
    }

    public static void enable() {
        active = true;
    }

    public static void disable() {
        active = false;
    }

    public static boolean isActive() {
        return active && hasRotation;
    }

    public static float getServerYaw() {
        return serverYaw;
    }

    public static float getServerPitch() {
        return serverPitch;
    }
}
