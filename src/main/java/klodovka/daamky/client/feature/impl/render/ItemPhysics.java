package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;

@FeatureInfo(
    name = "ItemPhysics",
    description = "feature.impl.render.itemphysics",
    displayName = "feature.impl.render.itemphysics",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class ItemPhysics extends Feature {
    private final NumberSetting spinSpeed = new NumberSetting("itemphysics.spinSpeed", 100.0F, 25.0F, 300.0F, 25.0F, Unit.PERCENT);

    public static ItemPhysics getInstance() {
        return Daamky.getInstance().getFeatureManager().getFeature(ItemPhysics.class);
    }

    public static boolean isActive() {
        ItemPhysics itemPhysics = getInstance();
        return itemPhysics != null && itemPhysics.isEnabled();
    }

    public float getSpinSpeed() {
        return 20.0F * this.spinSpeed.getValue() / 100.0F;
    }
}
