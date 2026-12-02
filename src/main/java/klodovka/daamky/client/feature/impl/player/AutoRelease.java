package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.MultiSetting;

@FeatureInfo(
    name = "AutoRelease",
    description = "feature.impl.player.autorelease",
    displayName = "feature.impl.player.autorelease",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_ITEMS
)
public final class AutoRelease extends Feature {
    private final MultiSetting items = new MultiSetting(
        "autorelease.items", BooleanSetting.of("bow", true), BooleanSetting.of("crossbow", true), BooleanSetting.of("trident", true)
    );
    private final ModeSetting bowMode = new ModeSetting("autorelease.bowMode", new String[]{"spam", "max"}).setValue("max").setVisibleWhen(() -> this.items.has("bow"));

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        label38: {
            if (mc.player != null && mc.gameMode != null && mc.player.isUsingItem()) {
                ItemStack itemStack = mc.player.getUseItem();
                Item item = itemStack.getItem();
                int i = mc.player.getTicksUsingItem();
                boolean flag = item instanceof BowItem;
                MultiSetting multiSetting = this.items;
                if (flag) {
                    boolean flag2 = multiSetting.has("bow");
                    ModeSetting modeSetting = this.bowMode;
                    if (flag2 && (modeSetting.is("spam") ? 3 <= i : 20 <= i)) {
                        break label38;
                    }
                }

                if (item instanceof CrossbowItem && multiSetting.has("crossbow")) {
                    int i2 = this.getQuickChargeLevel(itemStack);
                    int i3 = (int)(Integer.toUnsignedLong(i2) * 4L);
                    int i4 = i2 + i3;
                    if (25 - i4 <= i) {
                        break label38;
                    }
                }

                if (item instanceof TridentItem && multiSetting.has("trident") && i >= 10) {
                    break label38;
                }
            }

            return;
        }

        MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
        LocalPlayer clientPlayerEntity = mc.player;
        clientPlayerInteractionManager.releaseUsingItem(clientPlayerEntity);
    }

    private int getQuickChargeLevel(ItemStack itemStack) {
        if (mc.level != null) {
            if (itemStack.isEnchanted()) {
                RegistryAccess dynamicRegistryManager = mc.level.registryAccess();
                ResourceKey registryKey = Registries.ENCHANTMENT;
                Registry registry = dynamicRegistryManager.lookupOrThrow(registryKey);
                ResourceKey registryKey2 = Enchantments.QUICK_CHARGE;
                return EnchantmentHelper.getItemEnchantmentLevel(registry.getOrThrow(registryKey2), itemStack);
            } else {
                return 0;
            }
        } else {
            return 0;
        }
    }
}
