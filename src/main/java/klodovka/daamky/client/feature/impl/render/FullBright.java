package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.ModeSetting;

@FeatureInfo(
    name = "FullBright",
    description = "feature.impl.render.fullbright",
    displayName = "feature.impl.render.fullbright",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class FullBright extends Feature {
    private final ModeSetting mode = new ModeSetting("fullbright.mode", new String[]{"gamma", "night_vision"});

    public static FullBright getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(FullBright.class);
    }

    public static boolean isGamma() {
        FullBright fullBright = getInstance();
        return fullBright != null && fullBright.isEnabled() && fullBright.mode.is("gamma");
    }

    public static boolean isNightVision() {
        FullBright fullBright = getInstance();
        return fullBright != null && fullBright.isEnabled() && fullBright.mode.is("night_vision");
    }

    public ModeSetting getMode() {
        return this.mode;
    }
}
