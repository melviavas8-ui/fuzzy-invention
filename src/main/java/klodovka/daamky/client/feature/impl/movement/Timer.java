package klodovka.daamky.client.feature.impl.movement;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;

@FeatureInfo(
    name = "Timer",
    description = "feature.impl.movement.timer",
    displayName = "feature.impl.movement.timer",
    category = Category.MOVEMENT,
    subcategory = Subcategory.SPEED
)
public final class Timer extends Feature {
    private final NumberSetting amount = new NumberSetting("timer.amount", 2.0F, 0.1F, 5.0F, 0.01F, Unit.EMPTY);

    public static Timer getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(Timer.class);
    }

    @Override
    public void onEnable() {
        Daamky.guiScale = 1.0F;
        super.onEnable();
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld()) {
            if (!this.isUsingItem()) {
                Daamky.guiScale = this.amount.getValue();
            } else {
                Daamky.guiScale = 1.0F;
            }
        }
    }

    boolean isUsingItem() {
        return mc.player.getTicksUsingItem() != 0;
    }
}
