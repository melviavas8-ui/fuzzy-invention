package klodovka.daamky.client.feature.impl.movement;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.MultiSetting;

@FeatureInfo(
    name = "NoPush",
    description = "feature.impl.movement.nopush",
    displayName = "feature.impl.movement.nopush",
    category = Category.MOVEMENT,
    subcategory = Subcategory.MOVEMENT_TERRAIN
)
public final class NoPush extends Feature {
    public final MultiSetting pushes = new MultiSetting(
        "nopush.pushes",
        BooleanSetting.of("blocks", true),
        BooleanSetting.of("mechanisms", false),
        BooleanSetting.of("water", false),
        BooleanSetting.of("bubbles", false),
        BooleanSetting.of("entities", true),
        BooleanSetting.of("fishing_rod", true),
        BooleanSetting.of("world_border", false)
    );

    public static NoPush getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(NoPush.class);
    }
}
