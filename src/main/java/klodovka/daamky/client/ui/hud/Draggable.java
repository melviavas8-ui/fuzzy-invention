package klodovka.daamky.client.ui.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import klodovka.daamky.client.render.font.Fonts;
import klodovka.daamky.client.render.font.MsdfFont;

public interface Draggable {
    MsdfFont HEADER_FONT = Fonts.INTER_SEMIBOLD;
    MsdfFont BODY_FONT = Fonts.INTER_MEDIUM;
    float PADDING = 6.0F;
    float SPACING = 6.0F;
    float HEADER_HEIGHT = 7.0F;

    void render(GuiGraphicsExtractor drawContext);
}
