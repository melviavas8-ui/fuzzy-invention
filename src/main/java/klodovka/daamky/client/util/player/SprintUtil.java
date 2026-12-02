package klodovka.daamky.client.util.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import klodovka.daamky.client.event.impl.SprintResetEvent;
import klodovka.daamky.client.feature.impl.movement.NoSlow;
import klodovka.daamky.client.util.compat.ProtocolUtil;

public final class SprintUtil {
    private SprintUtil() {
    }

    public static boolean shouldStopSprint(LocalPlayer clientPlayerEntity) {
        if (clientPlayerEntity != null && ProtocolUtil.isLegacyServer()) {
            SprintResetEvent sprintResetEvent = new SprintResetEvent(SprintResetEvent.Reason.LEGACY);
            sprintResetEvent.post();
            if (sprintResetEvent.isCancelled()) {
                return false;
            }

            if (clientPlayerEntity.isSwimming()) {
                return !clientPlayerEntity.isInWater();
            }

            if (!clientPlayerEntity.isFallFlying() && !clientPlayerEntity.isMovingSlowly()) {
                if (clientPlayerEntity.isPassenger()) {
                    Entity entity = clientPlayerEntity.getVehicle();
                    if (entity == null || entity.getType() != EntityTypes.CAMEL) {
                        return true;
                    }
                } else {
                    NoSlow noSlow = NoSlow.getInstance();
                    if ((noSlow == null || !noSlow.isEnabled() || !noSlow.modes.has("food")) && clientPlayerEntity.isUsingItem() && !clientPlayerEntity.isUnderWater()) {
                        return true;
                    }

                    if (clientPlayerEntity.isInWater() && !clientPlayerEntity.isUnderWater()) {
                        return true;
                    }

                    if (clientPlayerEntity.horizontalCollision && !clientPlayerEntity.minorHorizontalCollision) {
                        return true;
                    }
                }

                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    public static boolean canSprint(LocalPlayer clientPlayerEntity) {
        if (clientPlayerEntity == null) {
            return false;
        } else if (!ProtocolUtil.isLegacyServer()) {
            return true;
        } else {
            return clientPlayerEntity.horizontalCollision ? false : clientPlayerEntity.onGround() || clientPlayerEntity.isUnderWater();
        }
    }
}
