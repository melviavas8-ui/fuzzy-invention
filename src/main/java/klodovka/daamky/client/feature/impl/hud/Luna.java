package klodovka.daamky.client.feature.impl.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import klodovka.daamky.client.feature.Beta;
import klodovka.daamky.client.feature.BetaScope;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.Radius;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.render.texture.AnimatedIcon;
import klodovka.daamky.client.setting.DragSetting;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Setting;
import klodovka.daamky.client.ui.drag.DragComponent;
import klodovka.daamky.client.util.color.ColorUtil;

@Beta(scope = BetaScope.ONLY_ADMIN)
@FeatureInfo(
    name = "Luna",
    description = "feature.impl.hud.luna",
    displayName = "feature.impl.hud.luna",
    category = Category.INTERFACE,
    subcategory = Subcategory.HUD_INFORMATION
)
public class Luna extends Feature {
    private static final AnimatedIcon[] STICKERS = new AnimatedIcon[]{
        AnimatedIcon.LUNA, AnimatedIcon.LUNA_2, AnimatedIcon.LUNA_3, AnimatedIcon.LUNA_4, AnimatedIcon.LUNA_5
    };
    private final ModeSetting sticker = (ModeSetting)((Setting<?>)new ModeSetting("luna.sticker", new String[]{"1", "2", "3", "4", "5"})).setDisplayName("Sticker");
    private final NumberSetting size = (NumberSetting)new NumberSetting("luna.size", 60.0F, 20.0F, 200.0F, 1.0F).setDisplayName("Size");
    private final NumberSetting radius = (NumberSetting)new NumberSetting("luna.radius", 6.0F, 0.0F, 40.0F, 0.5F).setDisplayName("Radius");
    private final DragSetting draggable = new DragSetting(this.getInfo().name(), 20.0F, 40.0F).setSize(60.0F, 60.0F).onInput(this);

    public Luna() {
        this.draggable.onInput((drawContext, i, i2, f) -> this.renderSticker(drawContext));
        DragComponent.register(this.draggable);
    }

    private void renderSticker(GuiGraphicsExtractor drawContext) {
        this.draggable.setDraggable(this::isEnabled);
        float f = this.size.getValue();
        this.draggable.setSize(f, f);
        if (this.isEnabled()) {
            new RenderUtil(drawContext, this.draggable.position2.x, this.draggable.position2.y, f, f)
                .spriteBlended(this.getSelectedSticker(), 0.0F, 0.0F, f, f, ColorUtil.WHITE, Radius.all(this.radius.getValue()));
        }
    }

    private AnimatedIcon getSelectedSticker() {
        int i = 0;

        try {
            i = Integer.parseInt(this.sticker.getValue()) - 1;
        } catch (NumberFormatException numberFormatException) {
        }

        if (i < 0) {
            i = 0;
        }

        if (i >= STICKERS.length) {
            i = STICKERS.length - 1;
        }

        return STICKERS[i];
    }
}
