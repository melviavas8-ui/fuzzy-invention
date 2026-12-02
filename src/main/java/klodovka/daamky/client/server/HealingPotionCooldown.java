package klodovka.daamky.client.server;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.feature.component.ItemCooldownTrackerComponent;

public final class HealingPotionCooldown extends FeatureComponent {
    public static final Identifier COOLDOWN_ID = Identifier.fromNamespaceAndPath("daamky", "healing_potion");
    private static final int COOLDOWN_TICKS = 400;
    private long lastUseCount;
    private boolean cooldownActive;

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld()) {
            long l = ItemCooldownTrackerComponent.getInstance().getRemainingMs(mc.player, CooldownItem.HEALING_POTION);
            boolean flag = l > this.lastUseCount;
            this.lastUseCount = l;
            ItemCooldowns itemCooldownManager = mc.player.getCooldowns();
            boolean flag2;
            if (!ServerManager.isFunTime()) {
                flag2 = ServerManager.isSpookyTime();
            } else {
                flag2 = true;
            }

            if (flag2 && ServerManager.isInPvp()) {
                if (flag) {
                    itemCooldownManager.addCooldown(COOLDOWN_ID, 400);
                    this.cooldownActive = true;
                }
            } else {
                if (this.cooldownActive) {
                    itemCooldownManager.removeCooldown(COOLDOWN_ID);
                    this.cooldownActive = false;
                }
            }
        }
    }
}
