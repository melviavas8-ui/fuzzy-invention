package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.NumberSetting;

@FeatureInfo(
    name = "MotionBlur",
    description = "feature.impl.render.motionblur",
    displayName = "feature.impl.render.motionblur",
    category = Category.VISUALS,
    subcategory = Subcategory.CAMERA
)
public final class MotionBlur extends Feature {
    private final NumberSetting strength = new NumberSetting("motionblur.strength", 1.0F, 0.1F, 3.0F, 0.1F);

    public static MotionBlur getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(MotionBlur.class);
    }

    public NumberSetting getStrength() {
        return this.strength;
    }
}
