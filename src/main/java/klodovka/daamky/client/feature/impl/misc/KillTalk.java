package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.EntityRemoveEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.TextSetting;

@FeatureInfo(name = "KillTalk", displayName = "feature.impl.misc.killtalk", category = Category.MISC, subcategory = Subcategory.MISC_CHAT)
public class KillTalk extends Feature {
    private final TextSetting message = new TextSetting("killtalk.message", "Игрок {name} был уничтожен!");
    private Player lastTarget;

    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (attackEntityEvent.getTarget() instanceof Player playerEntity) {
            this.lastTarget = playerEntity;
        }
    }

    @EventHandler
    public void onEntityRemove(EntityRemoveEvent entityRemoveEvent) {
        if (mc.player != null && this.lastTarget != null && entityRemoveEvent.getEntity() == this.lastTarget) {
            if (entityRemoveEvent.getReason() == RemovalReason.KILLED || this.lastTarget.getHealth() <= 0.0F || this.lastTarget.isDeadOrDying()) {
                String string = this.message.getValue().replace("{name}", this.lastTarget.getGameProfile().name());
                if (string.startsWith("/")) {
                    mc.player.connection.sendCommand(string.substring(1));
                    this.lastTarget = null;
                } else {
                    mc.player.connection.sendChat(string);
                    this.lastTarget = null;
                }
            }
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.lastTarget = null;
    }

    public TextSetting getMessage() {
        return this.message;
    }

    public Player getLastTarget() {
        return this.lastTarget;
    }
}
