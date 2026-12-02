package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.entity.Entity;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.EntityRaycastEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "NoFriendDamage",
    description = "feature.impl.misc.nofrienddamage",
    displayName = "feature.impl.misc.nofrienddamage",
    category = Category.MISC,
    subcategory = Subcategory.MISC_SAFETY
)
public final class NoFriendDamage extends Feature {
    @EventHandler
    public void onAttack(EntityRaycastEvent entityRaycastEvent) {
        if (Daamky.getInstance().getFriendManager().isFriend(entityRaycastEvent.getEntity().getName().getString())) {
            entityRaycastEvent.cancel();
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isSend()) {
            int entityId = -1;
            if (packetEvent.getPacket() instanceof ServerboundInteractPacket playerInteractEntityC2SPacket) {
                entityId = playerInteractEntityC2SPacket.entityId();
            } else if (packetEvent.getPacket() instanceof ServerboundAttackPacket attackPacket) {
                entityId = attackPacket.entityId();
            }
            if (entityId != -1) {
                Entity entity = mc.level.getEntity(entityId);
                if (entity != null && Daamky.getInstance().getFriendManager().isFriend(entity.getName().getString())) {
                    packetEvent.cancel();
                }
            }
        }
    }
}
