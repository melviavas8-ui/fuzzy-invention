package klodovka.daamky.client.util.rotation;

import net.minecraft.util.Mth;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PreRotationEvent;
import klodovka.daamky.client.feature.ComponentManager;
import klodovka.daamky.client.feature.FeatureComponent;

public final class RotationAnimator extends FeatureComponent {
    private float startYaw;
    private float startPitch;
    private float yawDelta;
    private float pitchDelta;
    private int progressTicks;
    private int durationTicks;

    public static void animate(float f, float f2, int i) {
        ComponentManager componentManager = Daamky.getInstance().getComponentManager();
        if (componentManager != null) {
            RotationAnimator rotationAnimator = componentManager.getComponent(RotationAnimator.class);
            if (rotationAnimator != null) {
                rotationAnimator.begin(f, f2, i);
            }
        }
    }

    private void begin(float f, float f2, int i) {
        if (mc.player != null && i > 0) {
            this.startYaw = mc.player.getYRot();
            this.startPitch = mc.player.getXRot();
            this.yawDelta = f;
            this.pitchDelta = f2;
            this.progressTicks = 0;
            this.durationTicks = i;
        }
    }

    @EventHandler
    public void onUpdate(PreRotationEvent preRotationEvent) {
        if (this.durationTicks > 0 && mc.player != null) {
            this.progressTicks++;
            float f = 0.5F - 0.5F * Mth.cos((float) Math.PI * this.progressTicks / this.durationTicks);
            mc.player.setYRot(this.startYaw + this.yawDelta * f);
            mc.player.setXRot(Mth.clamp(this.startPitch + this.pitchDelta * f, -90.0F, 90.0F));
            if (this.progressTicks >= this.durationTicks) {
                this.durationTicks = 0;
            }
        }
    }
}
