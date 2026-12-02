package klodovka.daamky.client.render;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public final class FoodSaturationOverlay {
    private static final boolean APPLESKIN_LOADED = FabricLoader.getInstance().isModLoaded("appleskin");
    private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");

    private FoodSaturationOverlay() {
    }

    public static boolean shouldRender(Player playerEntity) {
        return !APPLESKIN_LOADED && playerEntity.getFoodData().getSaturationLevel() >= 0.5F;
    }

    public static void render(GuiGraphicsExtractor drawContext, Player playerEntity, int i, int i2) {
        float f = playerEntity.getFoodData().getSaturationLevel();
        int i3 = i - 10;

        for (int i4 = 0; i4 < 10; i4++) {
            int i5 = i2 - i4 * 8 - 9;
            float f2 = f - i4 * 2;
            if (!(f2 < 0.5F)) {
                drawContext.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY, i5, i3, 9, 9);
                drawContext.blitSprite(RenderPipelines.GUI_TEXTURED, f2 >= 1.5F ? FOOD_FULL : FOOD_HALF, i5, i3, 9, 9);
            }
        }
    }
}
