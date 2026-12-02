package klodovka.daamky.client.event.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import klodovka.daamky.client.event.Event;

public final class Render3DEvent extends Event {
    private final Object worldContext;
    private final PoseStack matrices;
    private final Camera camera;
    private final float tickDelta;

    public Object getWorldContext() {
        return this.worldContext;
    }

    public PoseStack getMatrices() {
        return this.matrices;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }

    public Render3DEvent(Object worldRenderContext, PoseStack matrixStack, Camera camera2, float f) {
        this.worldContext = worldRenderContext;
        this.matrices = matrixStack;
        this.camera = camera2;
        this.tickDelta = f;
    }
}
