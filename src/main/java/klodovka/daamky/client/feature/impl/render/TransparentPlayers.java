package klodovka.daamky.client.feature.impl.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.duck.TransparentAlphaHolder;
import klodovka.daamky.api.duck.TransparentSmoothHolder;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.math.Interpolation;

@FeatureInfo(
    name = "TransparentPlayers",
    description = "feature.impl.render.transparentplayers",
    displayName = "feature.impl.render.transparentplayers",
    category = Category.VISUALS,
    subcategory = Subcategory.ENTITIES
)
public final class TransparentPlayers extends Feature {
    private static final ThreadLocal<Float> RENDER_ALPHA = ThreadLocal.withInitial(() -> 1.0F);
    private final NumberSetting distance = new NumberSetting("transparentplayers.distance", 8.0F, 2.0F, 32.0F, 0.5F, Unit.METER);

    public static TransparentPlayers getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager.getFeature(TransparentPlayers.class);
    }

    @Override
    public boolean enabled() {
        return this.isEnabled();
    }

    private float computeTargetAlpha(LivingEntityRenderState livingEntityRenderState) {
        if (this.enabled() && mc.player != null && livingEntityRenderState.entityType == EntityTypes.PLAYER) {
            double d = this.distance.getValue().floatValue();
            Vec3 vec3d = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            double d2 = vec3d.distanceToSqr(livingEntityRenderState.x, livingEntityRenderState.y, livingEntityRenderState.z);
            if (d2 > d * d) {
                return 1.0F;
            }

            float f = Mth.clamp((float)(Math.sqrt(d2) / d), 0.0F, 1.0F);
            float f2 = f * f * (3.0F - 2.0F * f);
            return Mth.clamp(f2 * 0.99F, 0.0F, 0.99F);
        } else {
            return 1.0F;
        }
    }

    public float getSmoothedAlpha(LivingEntity livingEntity, LivingEntityRenderState livingEntityRenderState) {
        if (livingEntity != mc.player && livingEntity instanceof Player) {
            float f = this.computeTargetAlpha(livingEntityRenderState);
            if (livingEntity instanceof TransparentSmoothHolder transparentSmoothHolder) {
                float f2 = transparentSmoothHolder.daamky$transparentSmooth();
                if (f2 < 0.0F) {
                    transparentSmoothHolder.daamky$setTransparentSmooth(f);
                    return f;
                } else {
                    float f3 = mc.getDeltaTracker().getGameTimeDeltaTicks();
                    float f4 = Mth.clamp(1.0F - (float)Math.exp(-0.2F * f3), 0.0F, 1.0F);
                    float f5 = Mth.clamp(Interpolation.interpolate(f2, f, f4), 0.0F, 1.0F);
                    transparentSmoothHolder.daamky$setTransparentSmooth(f5);
                    return f5;
                }
            } else {
                return f;
            }
        } else {
            return 1.0F;
        }
    }

    public float getAlpha(LivingEntityRenderState livingEntityRenderState) {
        return this.enabled() && livingEntityRenderState.entityType == EntityTypes.PLAYER
            ? Mth.clamp(((TransparentAlphaHolder)livingEntityRenderState).daamky$getTransparentAlpha(), 0.0F, 1.0F)
            : 1.0F;
    }

    public boolean isTransparent(LivingEntityRenderState livingEntityRenderState) {
        return this.enabled() && livingEntityRenderState.entityType == EntityTypes.PLAYER && this.getAlpha(livingEntityRenderState) < 1.0F;
    }

    public int applyRenderAlpha(int i) {
        return ColorUtil.multiplyAlpha(i, getRenderAlpha());
    }

    public int applyStateAlpha(int i, LivingEntityRenderState livingEntityRenderState) {
        return ColorUtil.setAlphaf(i, this.getAlpha(livingEntityRenderState));
    }

    public static void setRenderAlpha(float f) {
        RENDER_ALPHA.set(Mth.clamp(f, 0.0F, 1.0F));
    }

    public static void resetRenderAlpha() {
        RENDER_ALPHA.set(1.0F);
    }

    public static float getRenderAlpha() {
        return RENDER_ALPHA.get();
    }
}
