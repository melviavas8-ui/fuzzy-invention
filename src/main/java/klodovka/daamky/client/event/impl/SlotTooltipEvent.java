package klodovka.daamky.client.event.impl;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import klodovka.daamky.client.event.CancellableEvent;

public class SlotTooltipEvent extends CancellableEvent {
    private final GuiGraphicsExtractor context;
    private final Slot focusedSlot;
    private final int mouseX;
    private final int mouseY;

    public GuiGraphicsExtractor getContext() {
        return this.context;
    }

    public Slot getFocusedSlot() {
        return this.focusedSlot;
    }

    public int getMouseX() {
        return this.mouseX;
    }

    public int getMouseY() {
        return this.mouseY;
    }

    public SlotTooltipEvent(GuiGraphicsExtractor drawContext, Slot slot, int i, int i2) {
        this.context = drawContext;
        this.focusedSlot = slot;
        this.mouseX = i;
        this.mouseY = i2;
    }
}
