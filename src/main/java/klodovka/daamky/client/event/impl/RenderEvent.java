package klodovka.daamky.client.event.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import klodovka.daamky.client.event.Event;

public final class RenderEvent extends Event {
    private final RenderEvent.Type type;
    private final Object worldContext;
    private final PoseStack matrices;
    private final Camera camera;
    private final GuiGraphicsExtractor context;
    private final DeltaTracker tickCounter;
    private final double mouseX;
    private final double mouseY;
    private final float tickDelta;

    public static RenderEvent ofWorld(Object worldRenderContext, PoseStack matrixStack, Camera camera2, float f) {
        return new RenderEvent(RenderEvent.Type.THREE_D, worldRenderContext, matrixStack, camera2, null, null, 0.0, 0.0, f);
    }

    public static RenderEvent ofHudPost(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, float f, double d, double d2) {
        return new RenderEvent(RenderEvent.Type.TWO_D_POST, null, null, null, drawContext, renderTickCounter, d, d2, f);
    }

    public static RenderEvent ofHudPre(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, float f, double d, double d2) {
        return new RenderEvent(RenderEvent.Type.TWO_D_PRE, null, null, null, drawContext, renderTickCounter, d, d2, f);
    }

    public boolean isWorld() {
        return this.type == RenderEvent.Type.THREE_D;
    }

    public boolean isHudPost() {
        return this.type == RenderEvent.Type.TWO_D_POST;
    }

    public boolean isHudPre() {
        return this.type == RenderEvent.Type.TWO_D_PRE;
    }

    public RenderEvent.Type getType() {
        return this.type;
    }

    public Object getWorldContext() {
        return this.worldContext;
    }

    public PoseStack getMatrices() {
        return this.matrices;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public GuiGraphicsExtractor getContext() {
        return this.context;
    }

    public DeltaTracker getTickCounter() {
        return this.tickCounter;
    }

    public double getMouseX() {
        return this.mouseX;
    }

    public double getMouseY() {
        return this.mouseY;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }

    private RenderEvent(
        RenderEvent.Type type2,
        Object worldRenderContext,
        PoseStack matrixStack,
        Camera camera2,
        GuiGraphicsExtractor drawContext,
        DeltaTracker renderTickCounter,
        double d,
        double d2,
        float f
    ) {
        this.type = type2;
        this.worldContext = worldRenderContext;
        this.matrices = matrixStack;
        this.camera = camera2;
        this.context = drawContext;
        this.tickCounter = renderTickCounter;
        this.mouseX = d;
        this.mouseY = d2;
        this.tickDelta = f;
    }

    public enum Type {
        THREE_D,
        TWO_D_PRE,
        TWO_D_POST;
    }
}
