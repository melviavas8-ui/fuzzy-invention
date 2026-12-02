package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import klodovka.daamky.api.mixin.accessor.DrawContextAccessor;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.render.texture.LogoTexture;
import klodovka.daamky.client.util.ResourceUtil;
import klodovka.daamky.client.util.color.ColorUtil;

public final class LogoGlowRenderer {
    private static final float HIT_HALF_WIDTH = 0.24900001F;
    private static final float HIT_HALF_HEIGHT = 0.22299999F;
    private static DynamicTexture dataTexture;

    private LogoGlowRenderer() {
    }

    public static void draw(GuiGraphicsExtractor drawContext, Matrix3x2fc matrix3x2fc, int i, float f, float f2, float f3, float f4, LogoGlowRenderer.GlowData glowData) {
        if (drawContext != null && !(f <= 5.0E-4F)) {
            TextureSetup textureSetup = LogoTexture.getTextureSetup();
            if (textureSetup != null) {
                DynamicTexture nativeImageBackedTexture = getDataTexture();
                NativeImage nativeImage = nativeImageBackedTexture.getPixels();
                if (nativeImage != null) {
                    int i2 = glowData.pixels.length;

                    for (int i3 = 0; i3 < i2; i3++) {
                        nativeImage.setPixel(i3, 0, glowData.pixels[i3]);
                    }

                    nativeImageBackedTexture.upload();
                    GpuTextureView gpuTextureView = ResourceUtil.getView(nativeImageBackedTexture);
                    if (gpuTextureView != null) {
                        TextureSetup textureSetup2 = TextureSetup.doubleTexture(textureSetup.texure0(), textureSetup.sampler0(), gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                        float f5 = transformX(matrix3x2fc, 0.251F, 0.277F);
                        float f6 = transformY(matrix3x2fc, 0.251F, 0.277F);
                        float f7 = transformX(matrix3x2fc, 0.251F, 0.723F);
                        float f8 = transformY(matrix3x2fc, 0.251F, 0.723F);
                        float f9 = transformX(matrix3x2fc, 0.749F, 0.723F);
                        float f10 = transformY(matrix3x2fc, 0.749F, 0.723F);
                        float f11 = transformX(matrix3x2fc, 0.749F, 0.277F);
                        float f12 = transformY(matrix3x2fc, 0.749F, 0.277F);
                        Matrix3x2f matrix3x2f = new Matrix3x2f(drawContext.pose());
                        ScreenRectangle screenRect = GuiBoundsUtil.getScissor(drawContext);
                        ScreenRectangle screenRect2 = GuiBoundsUtil.computeBounds(
                            Math.min(Math.min(f5, f7), Math.min(f9, f11)),
                            Math.min(Math.min(f6, f8), Math.min(f10, f12)),
                            Math.max(Math.max(f5, f7), Math.max(f9, f11)),
                            Math.max(Math.max(f6, f8), Math.max(f10, f12)),
                            matrix3x2f,
                            screenRect
                        );
                        if (screenRect2 != null) {
                            int i4 = ColorUtil.setAlpha(i, Math.round(ColorUtil.alpha(i) * Mth.clamp(f, 0.0F, 1.0F)));
                            GuiRenderState guiRenderState = ((DrawContextAccessor)drawContext).daamky$getState();
                            guiRenderState.addGuiElement(
                                new LogoGlowRenderer.LogoGlowElement(
                                    textureSetup2,
                                    matrix3x2f,
                                    f5,
                                    f6,
                                    f7,
                                    f8,
                                    f9,
                                    f10,
                                    f11,
                                    f12,
                                    0.251F,
                                    0.277F,
                                    0.749F,
                                    0.723F,
                                    i4,
                                    packUnit(f2),
                                    packUnit(f3),
                                    f4,
                                    screenRect,
                                    screenRect2
                                )
                            );
                        }
                    }
                }
            }
        }
    }

    public static void close() {
        if (dataTexture != null) {
            dataTexture.close();
            dataTexture = null;
        }
    }

    private static DynamicTexture getDataTexture() {
        if (dataTexture == null) {
            dataTexture = new DynamicTexture(() -> ClientInfo.MOD_ID + "_logo_glow_data", 32, 1, false);
        }

        return dataTexture;
    }

    private static float transformX(Matrix3x2fc matrix3x2fc, float f, float f2) {
        return matrix3x2fc.m00() * f + matrix3x2fc.m10() * f2 + matrix3x2fc.m20();
    }

    private static float transformY(Matrix3x2fc matrix3x2fc, float f, float f2) {
        return matrix3x2fc.m01() * f + matrix3x2fc.m11() * f2 + matrix3x2fc.m21();
    }

    private static int packUnit(float f) {
        return Math.round(Mth.clamp(f, 0.0F, 1.0F) * 10000.0F);
    }

    public static final class GlowData {
        final int[] pixels = new int[32];

        public void setPoint(int i, float f, float f2, float f3, float f4, float f5, float f6) {
            this.pixels[i] = packPosition(f, f2);
            this.pixels[16 + i] = packArgb(Math.max(1, toByte(f3)), toByte(f4), toByte(f5 * 0.5F + 0.5F), toByte(f6 * 0.5F + 0.5F));
        }

        public void clearPoint(int i) {
            this.pixels[16 + i] = 0;
        }

        public void setCursor(float f, float f2, float f3, float f4, float f5) {
            boolean flag = Math.abs(f - 0.5F) <= 0.24900001F && Math.abs(f2 - 0.5F) <= 0.22299999F;
            this.pixels[12] = packPosition(f, f2);
            this.pixels[28] = packArgb(toByte(f3), flag ? 255 : 0, toByte(f4 * 0.5F + 0.5F), toByte(f5 * 0.5F + 0.5F));
        }

        private static int toByte(float f) {
            return Math.round(Mth.clamp(f, 0.0F, 1.0F) * 255.0F);
        }

        private static int packPosition(float f, float f2) {
            int i = Mth.clamp(Math.round((f + 0.5F) * 0.5F * 65535.0F), 0, 65535);
            int i2 = Mth.clamp(Math.round((f2 + 0.5F) * 0.5F * 65535.0F), 0, 65535);
            return packArgb(i >> 8, i & 0xFF, i2 >> 8, i2 & 0xFF);
        }

        private static int packArgb(int i, int i2, int i3, int i4) {
            return i4 << 24 | i << 16 | i2 << 8 | i3;
        }
    }

    record LogoGlowElement(
        TextureSetup textureSetup,
        Matrix3x2f pose,
        float x0,
        float y0,
        float x1,
        float y1,
        float x2,
        float y2,
        float x3,
        float y3,
        float u0,
        float v0,
        float u1,
        float v1,
        int color,
        int energy,
        int flash,
        float phase,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            this.emit(vertexConsumer, this.x0, this.y0, this.u0, this.v0);
            this.emit(vertexConsumer, this.x1, this.y1, this.u0, this.v1);
            this.emit(vertexConsumer, this.x2, this.y2, this.u1, this.v1);
            this.emit(vertexConsumer, this.x3, this.y3, this.u1, this.v0);
        }

        private void emit(VertexConsumer vertexConsumer, float f, float f2, float f3, float f4) {
            vertexConsumer.addVertexWith2DPose(this.pose, f, f2)
                .setColor(this.color)
                .setUv(f3, f4)
                .setUv1(this.energy, this.flash)
                .setUv2(0, 0)
                .setNormal(0.0F, 0.0F, 0.0F)
                .setLineWidth(this.phase);
        }

        @Override
        public RenderPipeline pipeline() {
            return Pipelines.LOGO_GLOW_GUI;
        }
    }
}
