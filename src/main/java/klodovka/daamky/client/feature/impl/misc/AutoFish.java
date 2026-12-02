package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.math.StopWatch;

@FeatureInfo(
    name = "AutoFish",
    description = "feature.impl.misc.autofish",
    displayName = "feature.impl.misc.autofish",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_ITEMS
)
public final class AutoFish extends Feature {
    private final NumberSetting recastDelay = new NumberSetting("autofish.recastDelay", 167.0F, 42.0F, 670.0F, 50.0F);
    private final ActionSequence scheduler = new ActionSequence();
    private final StopWatch catchTimer = new StopWatch();

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        this.scheduler.tick();
        if (!ServerManager.isNullWorld()) {
            if (this.scheduler.isFinished()) {
                InteractionHand hand = this.getRodHand();
                if (hand != null) {
                    FishingHook fishingBobberEntity = mc.player.fishing;
                    if (fishingBobberEntity != null) {
                        if (fishingBobberEntity.getDeltaMovement().y < -0.15 && this.catchTimer.hasPassed(1488.0) && fishingBobberEntity.isInWater()) {
                            this.catchTimer.reset();
                            int i = this.recastDelay.getValue().intValue();
                            this.scheduler
                                .clear()
                                .addDelayed(0, () -> mc.gameMode.useItem(mc.player, hand))
                                .addDelayed(i, () -> mc.gameMode.useItem(mc.player, hand));
                        }
                    }
                }
            }
        }
    }

    private InteractionHand getRodHand() {
        if (mc.player.getMainHandItem().is(Items.FISHING_ROD)) {
            return InteractionHand.MAIN_HAND;
        } else {
            return mc.player.getOffhandItem().is(Items.FISHING_ROD) ? InteractionHand.OFF_HAND : null;
        }
    }
}
