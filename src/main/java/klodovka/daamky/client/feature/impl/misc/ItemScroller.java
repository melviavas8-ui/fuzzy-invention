package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.math.StopWatch;

@FeatureInfo(
    name = "ItemScroller",
    description = "feature.impl.misc.itemscroller",
    displayName = "feature.impl.misc.itemscroller",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_INVENTORY
)
public final class ItemScroller extends Feature {
    public final NumberSetting delay = new NumberSetting("itemscroller.delay", 100.0F, 0.0F, 200.0F, 5.0F);
    public final StopWatch stopWatch = new StopWatch();

    public static ItemScroller getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(ItemScroller.class);
    }

    public boolean canQuickMove(AbstractContainerMenu screenHandler, Slot slot) {
        boolean flag = slot.index >= 36 && slot.index <= 44;
        if ((slot.index < 9 || slot.index > 35) && !flag) {
            return true;
        }

        int i = flag ? 9 : 36;
        int i2 = flag ? 35 : 44;
        ItemStack itemStack = slot.getItem();

        for (int i3 = i; i3 <= i2; i3++) {
            ItemStack itemStack2 = screenHandler.getSlot(i3).getItem();
            boolean flag2 = ItemStack.isSameItemSameComponents(itemStack2, itemStack) && itemStack2.getCount() < itemStack2.getMaxStackSize();
            if (itemStack2.isEmpty() || flag2) {
                return true;
            }
        }

        return false;
    }
}
