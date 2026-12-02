package klodovka.daamky.client.feature.impl.render;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.animation.ChunkAnimations;
import klodovka.daamky.client.animation.HudAnimations;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.MultiSetting;

@FeatureInfo(
    name = "Animations",
    description = "feature.impl.render.animations",
    displayName = "feature.impl.render.animations",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class Animations extends Feature {
    public final MultiSetting elements = new MultiSetting(
            "animations.elements",
            BooleanSetting.of("containers", true),
            BooleanSetting.of("perspective", true),
            BooleanSetting.of("chat", true),
            BooleanSetting.of("chat_open", true),
            BooleanSetting.of("typing", true),
            BooleanSetting.of("tab", true),
            BooleanSetting.of("chunks", true)
        )
        .setOnChange(this::syncChunkAnimations);

    public static Animations getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(Animations.class);
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        ChunkAnimations.INSTANCE.clear();
    }

    @EventHandler
    public void onRender2D(RenderEvent renderEvent) {
        if (renderEvent.isHudPost()) {
            HudAnimations.INSTANCE.renderClosingTabList(renderEvent.getContext());
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.syncChunkAnimations();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        ChunkAnimations.INSTANCE.setEnabled(false);
    }

    public boolean isEnabled(String string) {
        return this.isEnabled() && this.elements.has(string);
    }

    private void syncChunkAnimations() {
        ChunkAnimations chunkAnimations = ChunkAnimations.INSTANCE;
        if (this.isEnabled() && this.elements.has("chunks")) {
            chunkAnimations.setEnabled(true);
        } else {
            chunkAnimations.setEnabled(false);
        }
    }

    public MultiSetting getElements() {
        return this.elements;
    }
}
