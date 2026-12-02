package klodovka.daamky.client.feature.impl.hud;

import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.ui.lite.LiteClickGuiScreen;

@FeatureInfo(
    name = "ClickGui",
    description = "feature.impl.hud.clickgui",
    displayName = "feature.impl.hud.clickgui",
    category = Category.INTERFACE,
    subcategory = Subcategory.HUD_MISC,
    keys = {344, 260},
    autoEnabled = true,
    allowDisable = false
)
public final class ClickGui extends Feature {
    @EventHandler
    public void onMouseClick(ScreenMouseClickEvent screenMouseClickEvent) {
        if (screenMouseClickEvent.isPress() && screenMouseClickEvent.getScreen() == null && this.isBoundTo(screenMouseClickEvent.getButton())) {
            mc.gui.setScreen(LiteClickGuiScreen.getInstance());
        }
    }
}
