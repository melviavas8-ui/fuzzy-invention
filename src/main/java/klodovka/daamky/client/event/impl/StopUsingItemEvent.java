package klodovka.daamky.client.event.impl;

import net.minecraft.world.item.ItemStack;
import klodovka.daamky.client.event.CancellableEvent;

public final class StopUsingItemEvent extends CancellableEvent {
    private final ItemStack stack;

    public StopUsingItemEvent(ItemStack itemStack) {
        this.stack = itemStack;
    }

    public ItemStack getStack() {
        return this.stack;
    }
}
