package klodovka.daamky.client.event.impl;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import klodovka.daamky.client.event.Event;

public class HandledScreenRenderEvent extends Event {
    private final GuiGraphicsExtractor context;
    private final Slot focusedSlot;
    private final int backgroundWidth;
    private final int backgroundHeight;

    public GuiGraphicsExtractor getContext() {
        return this.context;
    }

    public Slot getFocusedSlot() {
        return this.focusedSlot;
    }

    public int getBackgroundWidth() {
        return this.backgroundWidth;
    }

    public int getBackgroundHeight() {
        return this.backgroundHeight;
    }

    public HandledScreenRenderEvent(GuiGraphicsExtractor drawContext, Slot slot, int i, int i2) {
        this.context = drawContext;
        this.focusedSlot = slot;
        this.backgroundWidth = i;
        this.backgroundHeight = i2;
    }
}
