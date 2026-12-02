package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.animation.Animation;
import klodovka.daamky.client.animation.Easings;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.ScreenMouseScrollEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.ValueBind;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.KeybindSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.Key;

@FeatureInfo(
    name = "CameraTweaks",
    description = "feature.impl.render.cameratweaks",
    displayName = "feature.impl.render.cameratweaks",
    category = Category.VISUALS,
    subcategory = Subcategory.CAMERA
)
public final class CameraTweaks extends Feature {
    public final BooleanSetting disableCollisions = new BooleanSetting("cameratweaks.disableCollisions", true);
    public final NumberSetting distance = new NumberSetting("cameratweaks.distance", 4.0F, 1.0F, 10.0F, 0.1F).setVisibleWhen(this.disableCollisions::getValue);
    public final KeybindSetting zoomBind = new KeybindSetting("cameratweaks.zoomBind");
    private final Animation zoomAnimation = new Animation();
    private final Animation zoomFovAnimation = new Animation();
    private float zoomAmount = 50.0F;

    public CameraTweaks() {
        this.zoomFovAnimation.forceValue(this.zoomAmount);
    }

    public static CameraTweaks getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(CameraTweaks.class);
    }

    @EventHandler
    public void onMouseScroll(ScreenMouseScrollEvent screenMouseScrollEvent) {
        if (this.isZooming()) {
            this.zoomAmount = Math.max(30.0F, Math.min(90.0F, this.zoomAmount + (float)screenMouseScrollEvent.getVerticalAmount() * 5.0F));
            this.zoomFovAnimation.animate(this.zoomAmount, 0.18, Easings.QUART_OUT);
            screenMouseScrollEvent.setCancelled(true);
        }
    }

    public float applyZoom(float f) {
        this.zoomAnimation.update();
        this.zoomAnimation.animate(this.isZooming() ? 1.0 : 0.0, 0.18, Easings.QUART_OUT);
        this.zoomFovAnimation.update();
        double d = this.zoomAnimation.getValue();
        return d <= 1.0E-4 ? f : (float)Math.max(1.0, f - this.zoomFovAnimation.getValue() * d);
    }

    private boolean isZooming() {
        if (this.isEnabled() && mc.gui.screen() == null) {
            if (Key.isPressed(this.zoomBind.getDefaultValue())) {
                return true;
            }

            for (ValueBind valueBind : this.zoomBind.getBinds()) {
                if (Key.isPressed(valueBind.getKey())) {
                    return true;
                }
            }
        }

        return false;
    }

    public BooleanSetting getDisableCollisions() {
        return this.disableCollisions;
    }

    public NumberSetting getDistance() {
        return this.distance;
    }

    public KeybindSetting getZoomBind() {
        return this.zoomBind;
    }

    public Animation getZoomAnimation() {
        return this.zoomAnimation;
    }

    public Animation getZoomFovAnimation() {
        return this.zoomFovAnimation;
    }

    public float getZoomAmount() {
        return this.zoomAmount;
    }
}
