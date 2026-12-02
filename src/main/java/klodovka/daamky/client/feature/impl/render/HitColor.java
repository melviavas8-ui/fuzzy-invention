package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.ColorSetting;

@FeatureInfo(
    name = "HitColor",
    description = "feature.impl.render.hitcolor",
    displayName = "feature.impl.render.hitcolor",
    category = Category.VISUALS,
    subcategory = Subcategory.ENTITIES
)
public final class HitColor extends Feature {
    private final ColorSetting color = new ColorSetting("hitcolor.color", -16718337);

    public static HitColor getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(HitColor.class);
    }

    public int getColor() {
        return this.color.getValue();
    }
}
