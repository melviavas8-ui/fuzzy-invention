package klodovka.daamky.client.feature.impl.player;

import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "Immortality",
    description = "feature.impl.player.immortality",
    displayName = "feature.impl.player.immortality",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class Immortality extends Feature {
    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isSend() && packetEvent.getPacket() instanceof ServerboundAcceptTeleportationPacket) {
            packetEvent.cancel();
        }
    }
}
