package klodovka.daamky.client.event.impl;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import klodovka.daamky.client.event.Event;

public final class Render2DEvent extends Event {
    private final GuiGraphicsExtractor context;
    private final DeltaTracker tickCounter;
    private final float tickDelta;
    private final double mouseX;
    private final double mouseY;

    public GuiGraphicsExtractor getContext() {
        return this.context;
    }

    public DeltaTracker getTickCounter() {
        return this.tickCounter;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }

    public double getMouseX() {
        return this.mouseX;
    }

    public double getMouseY() {
        return this.mouseY;
    }

    public Render2DEvent(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, float f, double d, double d2) {
        this.context = drawContext;
        this.tickCounter = renderTickCounter;
        this.tickDelta = f;
        this.mouseX = d;
        this.mouseY = d2;
    }
}
