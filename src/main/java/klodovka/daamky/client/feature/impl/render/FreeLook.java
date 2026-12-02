package klodovka.daamky.client.feature.impl.render;

import net.minecraft.client.CameraType;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.FreeLookComponent;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.util.math.StopWatch;

@FeatureInfo(
    name = "FreeLook",
    description = "feature.impl.render.freelook",
    displayName = "feature.impl.render.freelook",
    category = Category.VISUALS,
    subcategory = Subcategory.CAMERA
)
public final class FreeLook extends Feature {
    private final ModeSetting mode = new ModeSetting("freelook.mode", new String[]{"camera", "head"});
    private final StopWatch returnTimer = new StopWatch();
    private CameraType savedPerspective = CameraType.FIRST_PERSON;

    public static FreeLook getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(FreeLook.class);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (mc.options != null) {
            this.savedPerspective = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }

        FreeLookComponent.setHeadActive(true);
        this.returnTimer.reset();
    }

    @Override
    public void onEnable() {
        if (this.mode.is("head") && mc.player != null) {
            FreeLookComponent.setYaw(mc.player.getYRot());
            FreeLookComponent.setPitch(mc.player.getXRot());
        }

        FreeLookComponent.setHeadActive(false);
        if (mc.options != null) {
            mc.options.setCameraType(this.savedPerspective);
        }

        this.returnTimer.delay(400L);
        super.onEnable();
    }

    public ModeSetting getMode() {
        return this.mode;
    }

    public StopWatch getReturnTimer() {
        return this.returnTimer;
    }

    public CameraType getSavedPerspective() {
        return this.savedPerspective;
    }
}
