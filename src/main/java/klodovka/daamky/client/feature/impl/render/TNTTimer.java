package klodovka.daamky.client.feature.impl.render;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.RenderEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.GuiRenderUtil;
import klodovka.daamky.client.render.ProjectionUtil;
import klodovka.daamky.client.render.RenderUtil;
import klodovka.daamky.client.render.font.Fonts;
import klodovka.daamky.client.util.color.ColorUtil;

@FeatureInfo(
    name = "TNTTimer",
    description = "feature.impl.render.tnttimer",
    displayName = "feature.impl.render.tnttimer",
    category = Category.VISUALS,
    subcategory = Subcategory.WORLD
)
public final class TNTTimer extends Feature {
    private static final float FONT_SIZE = 7.0F;
    private static final float MAX_FUSE_TICKS = 80.0F;

    @EventHandler
    public void onRender(RenderEvent renderEvent) {
        if (renderEvent.isHudPost() && mc.player != null && mc.level != null) {
            GuiGraphicsExtractor drawContext = renderEvent.getContext();
            float f = renderEvent.getTickDelta();

            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity instanceof PrimedTnt tntEntity) {
                    Vec3 vec3d = ProjectionUtil.getInterpolatedPos(entity, f);
                    Vector2f vector2f = ProjectionUtil.worldToScreen(vec3d.x, vec3d.y + tntEntity.getBbHeight() + 0.5, vec3d.z);
                    if (vector2f != null) {
                        int i = Math.max(0, tntEntity.getFuse());
                        String string = String.format(Locale.US, "%.1fs", i / 20.0F);
                        float f2 = Mth.clamp(i / 80.0F, 0.0F, 1.0F);
                        int i2 = ColorUtil.interpolate(ColorUtil.rgb(60, 200, 90), ColorUtil.rgb(235, 64, 52), 1.0F - f2);
                        float f3 = Fonts.INTER_MEDIUM.getWidth(string, 7.0F);
                        float f4 = f3 + 8.0F;
                        float f5 = vector2f.x - f4 / 2.0F;
                        float f6 = vector2f.y - 11.0F / 2.0F;
                        GuiRenderUtil.drawPanel(drawContext, f5, f6, f4, 11.0F, 1.0F, 4.0F, false);
                        new RenderUtil(drawContext, f5, f6, f4, 11.0F).textCenter(Fonts.INTER_MEDIUM, string, i2, 7.0F, true);
                    }
                }
            }
        }
    }
}
