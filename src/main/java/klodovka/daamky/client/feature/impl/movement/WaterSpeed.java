package klodovka.daamky.client.feature.impl.movement;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.feature.impl.combat.TriggerBot;
import klodovka.daamky.client.util.player.MoveUtil;

@FeatureInfo(
    name = "WaterSpeed",
    description = "feature.impl.movement.waterspeed",
    displayName = "feature.impl.movement.waterspeed",
    category = Category.MOVEMENT,
    subcategory = Subcategory.SPEED
)
public final class WaterSpeed extends Feature {
    public static WaterSpeed getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(WaterSpeed.class);
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player != null && mc.player.connection != null) {
            LocalPlayer clientPlayerEntity = mc.player;
            TagKey tagKey = FluidTags.WATER;
            if (clientPlayerEntity.isEyeInFluid(tagKey) && !mc.player.isSwimming()) {
                boolean flag = MoveUtil.isMoving();
                if ((flag || mc.player.input.keyPresses.jump()) && !this.hasCombatTarget()) {
                    if (flag) {
                        mc.player.setSprinting(true);
                        mc.player.setSwimming(true);
                        return;
                    }

                    mc.player.setSwimming(true);
                    return;
                }
            }
        }
    }

    private boolean hasCombatTarget() {
        AttackAura attackAura = AttackAura.getInstance();
        if (attackAura != null && attackAura.isEnabled() && attackAura.target != null) {
            return true;
        } else {
            TriggerBot triggerBot = TriggerBot.getInstance();
            if (triggerBot != null) {
                return triggerBot.isEnabled() ? triggerBot.findTarget() != null : false;
            } else {
                return false;
            }
        }
    }
}
