package klodovka.daamky.client.feature.impl.misc;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.SlotClickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.MultiSetting;

@FeatureInfo(
    name = "LockSlot",
    description = "feature.impl.misc.lockslot",
    displayName = "feature.impl.misc.lockslot",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_INVENTORY
)
public final class LockSlot extends Feature {
    public final MultiSetting slots = new MultiSetting(
        "lockslot.slots",
        BooleanSetting.of("1", false),
        BooleanSetting.of("2", false),
        BooleanSetting.of("3", false),
        BooleanSetting.of("4", false),
        BooleanSetting.of("5", false),
        BooleanSetting.of("6", false),
        BooleanSetting.of("7", false),
        BooleanSetting.of("8", false),
        BooleanSetting.of("9", false)
    );
    public final BooleanSetting onlyPvP = new BooleanSetting("lockslot.onlyPvP", false);
    public final BooleanSetting includeInventory = new BooleanSetting("lockslot.includeInventory", false);

    public static LockSlot getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(LockSlot.class);
    }

    public boolean isSelectedSlotLocked() {
        return this.isActive() && mc.player != null ? this.isSlotLocked(mc.player.getInventory().getSelectedSlot()) : false;
    }

    @EventHandler
    public void onSlotClick(SlotClickEvent slotClickEvent) {
        if (this.isActive() && this.includeInventory.getValue()) {
            ContainerInput slotActionType = slotClickEvent.getActionType();
            if (slotActionType == ContainerInput.PICKUP || slotActionType == ContainerInput.THROW) {
                int i = this.toHotbarIndex(slotClickEvent.getSlotId());
                if (i != -1 && this.isSlotLocked(i)) {
                    slotClickEvent.cancel();
                }
            }
        }
    }

    private boolean isActive() {
        return !this.isEnabled() ? false : !this.onlyPvP.getValue() || ServerManager.isInPvp();
    }

    private boolean isSlotLocked(int i) {
        return i >= 0 && i <= 8 && this.slots.has(String.valueOf(i + 1));
    }

    private int toHotbarIndex(int i) {
        if (mc.player == null) {
            return -1;
        }

        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        if (screenHandler != null && i >= 0 && i < screenHandler.slots.size()) {
            Slot slot = screenHandler.getSlot(i);
            if (slot.container instanceof Inventory) {
                if (slot.container != mc.player.getInventory()) {
                    return -1;
                }

                int i2 = slot.getContainerSlot();
                if (i2 >= 0 && i2 <= 8) {
                    return i2;
                }

                return -1;
            }
        }

        return -1;
    }
}
