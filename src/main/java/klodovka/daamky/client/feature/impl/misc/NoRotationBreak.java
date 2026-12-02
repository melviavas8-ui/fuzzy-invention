package klodovka.daamky.client.feature.impl.misc;

import java.util.Set;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.PositionMoveRotation;
import klodovka.daamky.api.mixin.accessor.PlayerPositionAccessor;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "NoRotationBreak",
    description = "feature.impl.misc.norotationbreak",
    displayName = "feature.impl.misc.norotationbreak",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class NoRotationBreak extends Feature {
    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (mc.player != null) {
            if (packetEvent.getPacket() instanceof ClientboundPlayerPositionPacket playerPositionLookS2CPacket) {
                Set set = playerPositionLookS2CPacket.relatives();
                if (set.isEmpty()) {
                    PositionMoveRotation entityPosition = playerPositionLookS2CPacket.change();
                    PlayerPositionAccessor playerPositionAccessor = (PlayerPositionAccessor)(Object)entityPosition;
                    playerPositionAccessor.daamky$setYaw(mc.player.getYRot());
                    playerPositionAccessor.daamky$setPitch(mc.player.getXRot());
                }
            }
        }
    }
}
