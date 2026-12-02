package klodovka.daamky.client.feature.impl.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.color.ColorUtil;

@FeatureInfo(
    name = "SeeInvisibles",
    description = "feature.impl.render.seeinvisibles",
    displayName = "feature.impl.render.seeinvisibles",
    category = Category.VISUALS,
    subcategory = Subcategory.ENTITIES
)
public final class SeeInvisibles extends Feature {
    private final NumberSetting alpha = new NumberSetting("seeinvisibles.alpha", 75.0F, 1.0F, 100.0F, 1.0F, Unit.PERCENT);

    public static SeeInvisibles getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(SeeInvisibles.class);
    }

    @Override
    public boolean enabled() {
        return this.isEnabled();
    }

    public boolean shouldRender(LivingEntity livingEntity) {
        return this.enabled() && livingEntity instanceof Player && livingEntity.isInvisible();
    }

    public boolean shouldRenderState(LivingEntityRenderState livingEntityRenderState) {
        return this.enabled() && livingEntityRenderState.entityType == EntityTypes.PLAYER && livingEntityRenderState.isInvisible;
    }

    public int applyAlpha(int i) {
        return ColorUtil.setAlphaf(i, this.alpha.getValue() / 100.0F);
    }
}
