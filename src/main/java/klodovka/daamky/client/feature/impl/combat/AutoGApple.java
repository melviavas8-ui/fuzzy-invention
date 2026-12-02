package klodovka.daamky.client.feature.impl.combat;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.math.StopWatch;

@FeatureInfo(
    name = "AutoGApple",
    description = "feature.impl.combat.autogapple",
    displayName = "feature.impl.combat.autogapple",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_INVENTORY
)
public final class AutoGApple extends Feature {
    private final NumberSetting health = new NumberSetting("autogapple.health", 15.0F, 1.0F, 36.0F, 1.0F);
    private final NumberSetting delay = new NumberSetting("autogapple.delay", 0.0F, 0.0F, 2000.0F, 50.0F);
    private final BooleanSetting absorption = new BooleanSetting("autogapple.absorption", false);
    private final StopWatch timer = new StopWatch();
    private boolean eating;

    @Override
    public void onEnable() {
        super.onEnable();
        this.stopEating();
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (ServerManager.isNullWorld()) {
            this.stopEating();
        } else {
            if (this.hasGoldenApple()) {
                float f = mc.player.getHealth();
                boolean flag = this.absorption.getValue();
                NumberSetting numberSetting = this.health;
                float f2;
                if (flag) {
                    f2 = mc.player.getAbsorptionAmount();
                } else {
                    f2 = 0.0F;
                }

                float f3 = numberSetting.getValue();
                StopWatch stopWatch = this.timer;
                NumberSetting numberSetting2 = this.delay;
                boolean flag2 = this.eating;
                float f4 = ExactMath.add(f2, f);
                if (!(f3 >= f4)) {
                    this.eating = flag2;
                    this.stopEating();
                    return;
                }

                this.eating = flag2;
                double d = numberSetting2.getValue().longValue();
                if (stopWatch.hasPassed(d)) {
                    this.eating = true;
                    if (!mc.player.isUsingItem()) {
                        MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
                        LocalPlayer clientPlayerEntity = mc.player;
                        InteractionHand hand = InteractionHand.OFF_HAND;
                        clientPlayerInteractionManager.useItem(clientPlayerEntity, hand);
                    }

                    KeyMapping keyBinding = mc.options.keyUse;
                    boolean flag3 = mc.player.isUsingItem();
                    keyBinding.setDown(flag3);
                    return;
                }
            }

            this.stopEating();
        }
    }

    private boolean hasGoldenApple() {
        ItemStack itemStack = mc.player.getOffhandItem();
        Item item = Items.GOLDEN_APPLE;
        if (!itemStack.is(item)) {
            Item item2 = Items.ENCHANTED_GOLDEN_APPLE;
            return itemStack.is(item2);
        } else {
            return true;
        }
    }

    private void stopEating() {
        if (this.eating) {
            this.eating = false;
            mc.options.keyUse.setDown(false);
            this.timer.reset();
        }
    }
}
