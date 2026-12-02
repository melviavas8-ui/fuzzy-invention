package klodovka.daamky.client.server.donut;

import java.util.stream.IntStream;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.server.TradeBook;
import klodovka.daamky.client.util.IMinecraft;

public final class OrderDeliveryHelper implements IMinecraft {
    private final ChestMenu handler;
    private final Item item;
    private final OrderDeliveryHelper.SlotClicker clicker;
    private final long[] previousPrices = new long[9];

    public static boolean isContainerEmpty(ChestMenu genericContainerScreenHandler) {
        return IntStream.range(0, (genericContainerScreenHandler.getRowCount() - 1) * 9).allMatch(i -> genericContainerScreenHandler.getSlot(i).getItem().isEmpty());
    }

    public static boolean isOrderScreen(ChestMenu genericContainerScreenHandler) {
        int i = (genericContainerScreenHandler.getRowCount() - 1) * 9;
        boolean flag = IntStream.range(i, i + 9).anyMatch(i2 -> !genericContainerScreenHandler.getSlot(i2).getItem().isEmpty());
        return i >= 9 && isContainerEmpty(genericContainerScreenHandler) && flag;
    }

    public void deliver(int i) {
        int i2 = (this.handler.getRowCount() - 1) * 9;

        for (int i3 = 0; i3 < 9; i3++) {
            this.previousPrices[i3] = DonutPriceUtil.getItemPrice(this.handler.getSlot(i2 + i3).getItem());
        }

        int i4 = i;

        while (i4 > 0) {
            Slot slot = null;

            for (Slot slot2 : this.handler.slots) {
                boolean flag = slot2.container == mc.player.getInventory()
                    && TradeBook.isPlainItem(slot2.getItem(), this.item)
                    && slot2.getItem().getCount() <= i4;
                if (flag && (slot == null || slot2.getItem().getCount() > slot.getItem().getCount())) {
                    slot = slot2;
                }
            }

            if (slot == null) {
                break;
            }

            i4 -= slot.getItem().getCount();
            this.clicker.click(slot.index, 0, ContainerInput.QUICK_MOVE);
        }

        if (i4 > 0) {
            this.deliverSplit(i4);
        }
    }

    private void deliverSplit(int i) {
        Slot slot = null;

        for (Slot slot2 : this.handler.slots) {
            boolean flag = slot2.container == mc.player.getInventory() && TradeBook.isPlainItem(slot2.getItem(), this.item) && slot2.getItem().getCount() > i;
            if (flag && (slot == null || slot2.getItem().getCount() < slot.getItem().getCount())) {
                slot = slot2;
            }
        }

        int i2 = (this.handler.getRowCount() - 1) * 9;
        int i3 = IntStream.range(0, i2).filter(i4 -> this.handler.getSlot(i4).getItem().isEmpty()).findFirst().orElse(-1);
        if (slot != null && i3 != -1) {
            int i5 = slot.getItem().getCount();
            boolean flag2 = i == (i5 + 1) / 2;
            this.clicker.click(slot.index, flag2 ? 1 : 0, ContainerInput.PICKUP);
            if (!flag2 && i <= i5 - i) {
                for (int i6 = 0; i6 < i; i6++) {
                    this.clicker.click(i3, 1, ContainerInput.PICKUP);
                }

                this.clicker.click(slot.index, 0, ContainerInput.PICKUP);
            } else {
                if (!flag2) {
                    int i7 = 0;

                    for (int i8 = i5 - i; i7 < i8; i7++) {
                        this.clicker.click(slot.index, 1, ContainerInput.PICKUP);
                    }
                }

                this.clicker.click(i3, 0, ContainerInput.PICKUP);
            }
        }
    }

    public int countDelivered() {
        int i = (this.handler.getRowCount() - 1) * 9;
        int i2 = 0;

        for (int i3 = 0; i3 < i; i3++) {
            ItemStack itemStack = this.handler.getSlot(i3).getItem();
            if (itemStack.is(this.item)) {
                i2 += itemStack.getCount();
            }
        }

        return i2;
    }

    public long findChangedPrice() {
        int i = (this.handler.getRowCount() - 1) * 9;
        long l = -1L;

        for (int i2 = 0; i2 < 9; i2++) {
            long l2 = DonutPriceUtil.getItemPrice(this.handler.getSlot(i + i2).getItem());
            boolean flag = l2 > 0L && l2 != this.previousPrices[i2];
            if (flag && (l < 0L || l2 < l)) {
                l = l2;
            }
        }

        return l;
    }

    public void takeBack(int i) {
        ItemStack itemStack = this.handler.getCarried();

        for (Slot slot : this.handler.slots) {
            if (itemStack.isEmpty()) {
                break;
            }

            ItemStack itemStack2 = slot.getItem();
            boolean flag = itemStack2.isEmpty() || ItemStack.isSameItemSameComponents(itemStack2, itemStack) && itemStack2.getCount() < itemStack2.getMaxStackSize();
            if (slot.container == mc.player.getInventory() && flag) {
                this.clicker.click(slot.index, 0, ContainerInput.PICKUP);
                itemStack = this.handler.getCarried();
            }
        }

        int i2 = (this.handler.getRowCount() - 1) * 9;

        for (int i3 = 0; i3 < i2; i3++) {
            boolean flag2 = this.handler.getSlot(i3).getItem().is(this.item);
            if (flag2 || i > 0 && i3 < 9) {
                this.clicker.click(i3, 0, ContainerInput.QUICK_MOVE);
            }
        }
    }

    public OrderDeliveryHelper(ChestMenu genericContainerScreenHandler, Item item2, OrderDeliveryHelper.SlotClicker slotClicker) {
        this.handler = genericContainerScreenHandler;
        this.item = item2;
        this.clicker = slotClicker;
    }

    @FunctionalInterface
    public interface SlotClicker {
        void click(int i, int i2, ContainerInput slotActionType);
    }
}
