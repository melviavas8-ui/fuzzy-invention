package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import klodovka.daamky.api.mixin.accessor.DrawContextAccessor;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.ui.clickgui.component.SliderDrop;
import klodovka.daamky.client.util.color.ColorUtil;

public final class LiquidSliderRenderer {
    private LiquidSliderRenderer() {
    }

    public static void draw(
        GuiGraphicsExtractor drawContext, Matrix3x2fc matrix3x2fc, float f, float f2, float f3, float f4, int i, float f5, SliderDrop sliderDrop, float f6
    ) {
        if (drawContext != null && sliderDrop != null && !(f5 <= 5.0E-4F) && !(f3 <= 0.0F) && !(f4 <= 0.0F)) {
            ScreenRectangle screenRect = GuiBoundsUtil.getScissor(drawContext);
            ScreenRectangle screenRect2 = GuiBoundsUtil.computeBounds(f, f2, f + f3, f2 + f4, matrix3x2fc, screenRect);
            if (screenRect2 != null) {
                int i2 = ColorUtil.setAlpha(i, Math.round(ColorUtil.alpha(i) * Mth.clamp(f5, 0.0F, 1.0F)));
                GuiRenderState guiRenderState = ((DrawContextAccessor)drawContext).daamky$getState();
                guiRenderState.addGuiElement(
                    new LiquidSliderRenderer.LiquidSliderElement(
                        new Matrix3x2f(matrix3x2fc),
                        f,
                        f2,
                        f + f3,
                        f2 + f4,
                        i2,
                        packUnit(sliderDrop.getWaveAge()),
                        packUnit((sliderDrop.getPos() + 0.5F) * 0.5F),
                        packUnit(sliderDrop.getVelocity() * 0.5F + 0.5F),
                        packUnit((sliderDrop.getWaveAt() + 0.5F) * 0.5F),
                        Mth.clamp(sliderDrop.getHover(), 0.0F, 1.0F),
                        Mth.clamp(sliderDrop.getPress(), 0.0F, 1.0F),
                        Mth.clamp(sliderDrop.getPulseAge(), 0.0F, 1.0F),
                        f6,
                        screenRect,
                        screenRect2
                    )
                );
            }
        }
    }

    private static short packUnit(float f) {
        return (short)Mth.clamp(Math.round(f * 10000.0F), 0, 10000);
    }

    record LiquidSliderElement(
        Matrix3x2f pose,
        float x1,
        float y1,
        float x2,
        float y2,
        int color,
        short waveAge,
        short pos,
        short velocity,
        short waveAt,
        float hover,
        float press,
        float pulseAge,
        float time,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            this.emit(vertexConsumer, this.x1, this.y1, 0.0F, 0.0F);
            this.emit(vertexConsumer, this.x1, this.y2, 0.0F, 1.0F);
            this.emit(vertexConsumer, this.x2, this.y2, 1.0F, 1.0F);
            this.emit(vertexConsumer, this.x2, this.y1, 1.0F, 0.0F);
        }

        private void emit(VertexConsumer vertexConsumer, float f, float f2, float f3, float f4) {
            vertexConsumer.addVertexWith2DPose(this.pose, f, f2)
                .setColor(this.color)
                .setUv(f3, f4)
                .setUv1(this.waveAge, this.pos)
                .setUv2(this.velocity, this.waveAt)
                .setNormal(this.hover, this.press, this.pulseAge)
                .setLineWidth(this.time);
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public RenderPipeline pipeline() {
            return Pipelines.LIQUID_SLIDER_GUI;
        }
    }
}
