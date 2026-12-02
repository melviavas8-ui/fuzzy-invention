package klodovka.daamky.client.feature.impl.movement;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.TextSetting;

@FeatureInfo(name = "Baritone", displayName = "feature.impl.misc.baritone", category = Category.MOVEMENT, subcategory = Subcategory.MOVEMENT_ASSIST)
public final class Baritone extends Feature {
    private final TextSetting prefix = new TextSetting("baritone.prefix", "#", "#");
    final BooleanSetting improved = new BooleanSetting("baritone.improved", false);
    private boolean allowPlace;

    public static Baritone getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(Baritone.class);
    }

    public boolean isFreeLooking() {
        return false;
    }

    public float getInterpolatedYaw(float f) {
        return mc.player != null ? mc.player.getYRot() : 0.0F;
    }

    public float getInterpolatedPitch(float f) {
        return mc.player != null ? mc.player.getXRot() : 0.0F;
    }

    public String getPrefix() {
        String string = this.prefix.getValue();
        return string != null && !string.isEmpty() ? string : "#";
    }

    public void setAllowPlace(boolean allowPlace) {
        this.allowPlace = allowPlace;
    }

    public boolean isAllowPlace() {
        return this.allowPlace;
    }

    public void applySettingRestrictions() {
    }
}
