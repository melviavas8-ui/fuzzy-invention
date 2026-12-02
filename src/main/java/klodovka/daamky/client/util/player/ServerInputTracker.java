package klodovka.daamky.client.util.player;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;
import klodovka.daamky.api.mixin.accessor.ClientPlayerEntityAccessor;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.compat.ProtocolUtil;

public final class ServerInputTracker implements IMinecraft {
    private static volatile Input lastInput = Input.EMPTY;
    private static volatile boolean serverSprinting;
    private static volatile boolean inputSentThisTick;
    private static volatile boolean inputSentManually;
    private static volatile boolean pendingRestore;

    private ServerInputTracker() {
    }

    public static void sendInput(Input playerInput) {
        if (mc.player != null) {
            mc.player.connection.send(new ServerboundPlayerInputPacket(playerInput));
            inputSentManually = true;
        }
    }

    public static void restoreLastInput() {
        if (pendingRestore && mc.player != null) {
            pendingRestore = false;
            ((ClientPlayerEntityAccessor)mc.player).daamky$setLastPlayerInput(lastInput);
        }
    }

    public static void onPacketSend(Packet<?> packet) {
        if (packet instanceof ServerboundClientTickEndPacket) {
            inputSentThisTick = false;
            if (inputSentManually) {
                pendingRestore = true;
            }

            inputSentManually = false;
        }

        if (packet instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
            lastInput = playerInputC2SPacket.input();
            inputSentThisTick = true;
        }

        if (packet instanceof ServerboundPlayerCommandPacket clientCommandC2SPacket) {
            if (clientCommandC2SPacket.getAction() == Action.START_SPRINTING) {
                serverSprinting = true;
            }

            if (clientCommandC2SPacket.getAction() == Action.STOP_SPRINTING) {
                serverSprinting = false;
            }
        }
    }

    public static void onPacketReceive(Packet<?> packet) {
        if (packet instanceof ClientboundUpdateAdvancementsPacket && ((ClientboundUpdateAdvancementsPacket)packet).shouldReset()) {
            lastInput = Input.EMPTY;
            serverSprinting = false;
        }
    }

    public static void reset() {
        lastInput = Input.EMPTY;
        if (mc.player != null && mc.player.isSprinting()) {
            serverSprinting = true;
        } else {
            serverSprinting = false;
        }
    }

    private static boolean hasMovementInput() {
        Input playerInput = lastInput;
        boolean flag;
        if (playerInput.shift()) {
            flag = !ProtocolUtil.isOlderThan("1.21.9");
        } else {
            flag = false;
        }

        return playerInput.forward() || playerInput.backward() || playerInput.left() || playerInput.right() || playerInput.jump() || flag;
    }

    public static boolean isStandingStill() {
        boolean flag;
        if (mc.player != null && mc.player.isSwimming()) {
            flag = mc.player.onGround();
        } else {
            flag = false;
        }

        return !hasMovementInput() && (!serverSprinting || flag);
    }

    public static String describeInput() {
        Input playerInput = lastInput;
        StringBuilder builder = new StringBuilder();
        if (playerInput.forward()) {
            builder.append('W');
        }

        if (playerInput.backward()) {
            builder.append('S');
        }

        if (playerInput.left()) {
            builder.append('A');
        }

        if (playerInput.right()) {
            builder.append('D');
        }

        if (playerInput.jump()) {
            builder.append(" jump");
        }

        if (playerInput.shift()) {
            builder.append(" sneak");
        }

        if (serverSprinting) {
            builder.append(" sprint");
        }

        return builder.isEmpty() ? "standing" : builder.toString().strip();
    }

    public static Input getLastInput() {
        return lastInput;
    }

    public static boolean isInputSentThisTick() {
        return inputSentThisTick;
    }

    public static boolean isInputSentManually() {
        return inputSentManually;
    }
}
