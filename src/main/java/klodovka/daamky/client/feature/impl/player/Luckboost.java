package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;

@FeatureInfo(
    name = "Luckboost",
    description = "feature.impl.player.luckboost",
    displayName = "feature.impl.player.luckboost",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class Luckboost extends Feature {
    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player != null) {
            LocalPlayer clientPlayerEntity = mc.player;
            Holder registryEntry = MobEffects.LUCK;
            MobEffectInstance statusEffectInstance = clientPlayerEntity.getEffect(registryEntry);
            if (statusEffectInstance == null || statusEffectInstance.getDuration() <= 0) {
                LocalPlayer clientPlayerEntity2 = mc.player;
                Holder registryEntry2 = MobEffects.LUCK;
                MobEffectInstance statusEffectInstance2 = new MobEffectInstance(registryEntry2, 200, 0);
                clientPlayerEntity2.addEffect(statusEffectInstance2);
                return;
            }
        }
    }

    @Override
    public void onEnable() {
        if (mc.player != null) {
            LocalPlayer clientPlayerEntity = mc.player;
            Holder registryEntry = MobEffects.LUCK;
            clientPlayerEntity.removeEffect(registryEntry);
        }

        super.onEnable();
    }
}
