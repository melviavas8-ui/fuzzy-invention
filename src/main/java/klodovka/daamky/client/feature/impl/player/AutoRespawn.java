package klodovka.daamky.client.feature.impl.player;

import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.DeathScreenEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "AutoRespawn",
    description = "feature.impl.player.autorespawn",
    displayName = "feature.impl.player.autorespawn",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class AutoRespawn extends Feature {
    @EventHandler
    public void onDeath(DeathScreenEvent deathScreenEvent) {
        if (mc.player != null) {
            mc.player.respawn();
        }
    }
}
