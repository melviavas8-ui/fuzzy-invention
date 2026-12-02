package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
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
import klodovka.daamky.client.util.color.ColorUtil;

public final class ArcRenderer {
    private static final float ANGLE_SCALE = 16.0F;
    private static final float FRACTION_SCALE = 10000.0F;

    private ArcRenderer() {
    }

    public static void drawArc(
        GuiGraphicsExtractor drawContext,
        Matrix3x2fc matrix3x2fc,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6,
        float f7,
        float f8,
        int i,
        float f9,
        float f10
    ) {
        drawArc(drawContext, matrix3x2fc, f, f2, f3, f4, f5, f6, f7, f8, i, f9, f10, false);
    }

    public static void drawArc(
        GuiGraphicsExtractor drawContext,
        Matrix3x2fc matrix3x2fc,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6,
        float f7,
        float f8,
        int i,
        float f9,
        float f10,
        boolean flag
    ) {
        if (drawContext != null && !(f3 <= 0.0F) && !(f4 <= 0.0F) && !(f8 <= 5.0E-4F)) {
            if (!(f6 <= 0.0F) && !(f7 <= 0.0F)) {
                float f11 = Minecraft.getInstance().getWindow().getGuiScale() * matrix3x2fc.m00();
                ScreenRectangle screenRect = GuiBoundsUtil.getScissor(drawContext);
                ScreenRectangle screenRect2 = GuiBoundsUtil.computeBounds(f, f2, f + f3, f2 + f4, matrix3x2fc, screenRect);
                if (screenRect2 != null) {
                    int i2 = ColorUtil.setAlpha(i, Math.round(ColorUtil.alpha(i) * Mth.clamp(f8, 0.0F, 1.0F)));
                    short s = packAngle((f5 % 360.0F + 360.0F) % 360.0F);
                    short s2 = packAngle(Math.min(f6, 360.0F));
                    short s3 = packFraction(f9 - (float)Math.floor(f9));
                    short s4 = packFraction(f10);
                    GuiRenderState guiRenderState = ((DrawContextAccessor)drawContext).daamky$getState();
                    guiRenderState.addGuiElement(
                        new ArcRenderer.ArcElement(
                            new Matrix3x2f(matrix3x2fc),
                            f,
                            f2,
                            f + f3,
                            f2 + f4,
                            i2,
                            s,
                            s2,
                            s3,
                            s4,
                            f7 * f11 * (flag ? -1.0F : 1.0F),
                            screenRect,
                            screenRect2
                        )
                    );
                }
            }
        }
    }

    private static short packAngle(float f) {
        return (short)Mth.clamp(Math.round(f * 16.0F), 0, 32767);
    }

    private static short packFraction(float f) {
        return (short)Mth.clamp(Math.round(f * 10000.0F), 0, 32767);
    }

    record ArcElement(
        Matrix3x2f pose,
        float x1,
        float y1,
        float x2,
        float y2,
        int color,
        short startAngle,
        short sweepAngle,
        short shimmerPhase,
        short shimmerStrength,
        float thickness,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            this.emitVertex(vertexConsumer, this.x1, this.y1, 0.0F, 0.0F);
            this.emitVertex(vertexConsumer, this.x1, this.y2, 0.0F, 1.0F);
            this.emitVertex(vertexConsumer, this.x2, this.y2, 1.0F, 1.0F);
            this.emitVertex(vertexConsumer, this.x2, this.y1, 1.0F, 0.0F);
        }

        private void emitVertex(VertexConsumer vertexConsumer, float f, float f2, float f3, float f4) {
            vertexConsumer.addVertexWith2DPose(this.pose, f, f2)
                .setColor(this.color)
                .setUv(f3, f4)
                .setUv1(this.startAngle, this.sweepAngle)
                .setUv2(this.shimmerPhase, this.shimmerStrength)
                .setNormal(0.0F, 0.0F, 0.0F)
                .setLineWidth(this.thickness);
        }

        @Override
        public RenderPipeline pipeline() {
            return Pipelines.ARC_GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }
    }
}
