package klodovka.daamky.client.render.font;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import klodovka.daamky.api.mixin.accessor.DrawContextAccessor;
import klodovka.daamky.client.render.GuiBoundsUtil;
import klodovka.daamky.client.render.shader.Pipelines;

final class MsdfGlyphBatch {
    private MsdfGlyphBatch() {
    }

    static void submit(
        GuiGraphicsExtractor drawContext,
        TextureSetup textureSetup,
        Matrix3x2fc matrix3x2fc,
        float[] floats,
        int[] ints,
        int i,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6,
        float f7
    ) {
        if (drawContext != null && textureSetup != null && i > 0) {
            Matrix3x2f matrix3x2f = new Matrix3x2f(matrix3x2fc);
            GuiRenderState guiRenderState = ((DrawContextAccessor)drawContext).daamky$getState();
            ScreenRectangle screenRect = GuiBoundsUtil.getScissor(drawContext);
            ScreenRectangle screenRect2 = GuiBoundsUtil.computeBounds(f, f2, f3, f4, matrix3x2f, screenRect);
            if (screenRect2 != null) {
                guiRenderState.addGuiElement(new MsdfGlyphBatch.GlyphRenderState(textureSetup, matrix3x2f, floats, ints, i, toShort(f5), toShort(f6), f7, screenRect, screenRect2));
            }
        }
    }

    private static short toShort(float f) {
        return (short)Math.max(0, Math.min(32767, Math.round(f)));
    }

    record GlyphRenderState(
        TextureSetup textureSetup,
        Matrix3x2f pose,
        float[] geom,
        int[] colors,
        int quadCount,
        short atlasWidth,
        short atlasHeight,
        float distanceRange,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            for (int i = 0; i < this.quadCount; i++) {
                int i2 = i * 8;
                float f = this.geom[i2];
                float f2 = this.geom[i2 + 1];
                float f3 = this.geom[i2 + 2];
                float f4 = this.geom[i2 + 3];
                float f5 = this.geom[i2 + 4];
                float f6 = this.geom[i2 + 5];
                float f7 = this.geom[i2 + 6];
                float f8 = this.geom[i2 + 7];
                int i3 = this.colors[i];
                this.emit(vertexConsumer, f, f2, f5, f6, i3);
                this.emit(vertexConsumer, f, f4, f5, f8, i3);
                this.emit(vertexConsumer, f3, f4, f7, f8, i3);
                this.emit(vertexConsumer, f3, f2, f7, f6, i3);
            }
        }

        private void emit(VertexConsumer vertexConsumer, float f, float f2, float f3, float f4, int i) {
            vertexConsumer.addVertexWith2DPose(this.pose, f, f2).setUv(f3, f4).setColor(i).setUv2(this.atlasWidth, this.atlasHeight).setLineWidth(this.distanceRange);
        }

        @Override
        public RenderPipeline pipeline() {
            return Pipelines.MSDF_FONT_GUI;
        }
    }
}
