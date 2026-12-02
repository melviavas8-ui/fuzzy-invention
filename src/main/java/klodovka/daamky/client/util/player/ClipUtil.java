package klodovka.daamky.client.util.player;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import klodovka.daamky.client.util.IMinecraft;

public final class ClipUtil implements IMinecraft {
    private static final int MAX_SEARCH_DISTANCE = 384;

    private ClipUtil() {
    }

    public static void teleport(double d, double d2, double d3) {
        if (mc.player != null && mc.player.connection != null) {
            boolean flag = mc.player.horizontalCollision;
            sendPositionBurst(d, d2, d3, flag);
            sendRotationPacket(flag);
            sendPositionBurst(d, d2, d3, flag);
            sendRotationPacket(flag);
            sendPositionBurst(d, d2, d3, flag);
        }
    }

    private static void sendPositionBurst(double d, double d2, double d3, boolean flag) {
        for (int i = 0; i <= 20; i++) {
            mc.player.connection.send(new Pos(d, d2, d3, true, flag));
        }
    }

    private static void sendRotationPacket(boolean flag) {
        mc.player.connection.send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), -180.0F, 0.0F, false, flag));
    }

    public static OptionalInt findSurfaceY(double d, double d2, double d3, boolean flag) {
        if (mc.level != null && mc.player != null) {
            int i = Mth.floor(d2);
            int i2 = flag ? 1 : -1;

            for (int i3 = 1; i3 <= 384; i3++) {
                int i4 = i + i2 * i3;
                if (canStandAt(d, i4, d3)) {
                    return OptionalInt.of(i4);
                }
            }
        }

        return OptionalInt.empty();
    }

    private static boolean canStandAt(double d, int i, double d2) {
        AABB box = mc.player.getBoundingBox().move(d - mc.player.getX(), i - mc.player.getY(), d2 - mc.player.getZ());
        if (!mc.level.noCollision(mc.player, box)) {
            return false;
        }

        BlockPos blockPos = BlockPos.containing(d, i - 1, d2);
        return !mc.level.getBlockState(blockPos).getCollisionShape(mc.level, blockPos).isEmpty();
    }

    public static double parseDouble(String string) {
        try {
            return Double.parseDouble(string);
        } catch (NumberFormatException numberFormatException) {
            throw new IllegalArgumentException(string + " не является числом.");
        }
    }
}
