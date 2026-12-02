package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import klodovka.daamky.client.render.shader.FullscreenPass;
import klodovka.daamky.client.render.shader.Pipelines;

public final class BoxEspMaskRenderer implements AutoCloseable {
    TextureTarget maskTarget;

    public BoxEspMaskRenderer.Batch begin(int i) {
        RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int i2 = framebuffer.width;
        int i3 = framebuffer.height;
        if (this.maskTarget == null) {
            this.maskTarget = new TextureTarget("daamky_boxesp_mask", i2, i3, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        } else if (this.maskTarget.width != i2 || this.maskTarget.height != i3) {
            this.maskTarget.resize(i2, i3);
        }

        RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(this.maskTarget.getColorTexture(), new org.joml.Vector4f(0, 0, 0, 0), this.maskTarget.getDepthTexture(), 1.0);
        return new BoxEspMaskRenderer.Batch(i);
    }

    @Override
    public void close() {
        if (this.maskTarget != null) {
            this.maskTarget.destroyBuffers();
        }

        this.maskTarget = null;
    }

    static int faceId(Matrix4f matrix4f, int i, float f) {
        int i2 = Math.round(f * 16.0F) * 31 + Math.round(matrix4f.m30() * 16.0F) * 17 + Math.round(matrix4f.m31() * 16.0F) * 13 + Math.round(matrix4f.m32() * 16.0F);
        return 1 + i * 42 + Math.floorMod(i2, 42) << 24;
    }

    public final class Batch implements AutoCloseable {
        private final ByteBufferBuilder allocator = new ByteBufferBuilder(8192);
        private final int color;
        private BufferBuilder builder;
        private int boxCount;
        private boolean dirty;

        Batch(int i) {
            this.color = i;
        }

        public void addBox(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i) {
            if (this.boxCount >= 60000) {
                this.flush();
            }

            if (this.builder == null) {
                this.builder = new BufferBuilder(this.allocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            }

            Matrix4f matrix4f = matrixStack.last().pose();
            int i2 = i & 16777215;
            int i3 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 0, f2);
            int i4 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 1, f5);
            int i5 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 2, f3);
            int i6 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 3, f6);
            int i7 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 4, f);
            int i8 = i2 | BoxEspMaskRenderer.faceId(matrix4f, 5, f4);
            this.builder.addVertex(matrix4f, f, f2, f3).setColor(i3);
            this.builder.addVertex(matrix4f, f4, f2, f3).setColor(i3);
            this.builder.addVertex(matrix4f, f4, f2, f6).setColor(i3);
            this.builder.addVertex(matrix4f, f, f2, f6).setColor(i3);
            this.builder.addVertex(matrix4f, f, f5, f6).setColor(i4);
            this.builder.addVertex(matrix4f, f4, f5, f6).setColor(i4);
            this.builder.addVertex(matrix4f, f4, f5, f3).setColor(i4);
            this.builder.addVertex(matrix4f, f, f5, f3).setColor(i4);
            this.builder.addVertex(matrix4f, f, f2, f3).setColor(i5);
            this.builder.addVertex(matrix4f, f, f5, f3).setColor(i5);
            this.builder.addVertex(matrix4f, f4, f5, f3).setColor(i5);
            this.builder.addVertex(matrix4f, f4, f2, f3).setColor(i5);
            this.builder.addVertex(matrix4f, f4, f2, f6).setColor(i6);
            this.builder.addVertex(matrix4f, f4, f5, f6).setColor(i6);
            this.builder.addVertex(matrix4f, f, f5, f6).setColor(i6);
            this.builder.addVertex(matrix4f, f, f2, f6).setColor(i6);
            this.builder.addVertex(matrix4f, f, f2, f6).setColor(i7);
            this.builder.addVertex(matrix4f, f, f5, f6).setColor(i7);
            this.builder.addVertex(matrix4f, f, f5, f3).setColor(i7);
            this.builder.addVertex(matrix4f, f, f2, f3).setColor(i7);
            this.builder.addVertex(matrix4f, f4, f2, f3).setColor(i8);
            this.builder.addVertex(matrix4f, f4, f5, f3).setColor(i8);
            this.builder.addVertex(matrix4f, f4, f5, f6).setColor(i8);
            this.builder.addVertex(matrix4f, f4, f2, f6).setColor(i8);
            this.boxCount++;
            this.dirty = true;
        }

        private void flush() {
            if (this.builder != null) {
                MeshData builtBuffer = this.builder.build();
                this.builder = null;
                this.boxCount = 0;
                if (builtBuffer != null) {
                    GpuTextureView gpuTextureView = RenderTargets.color;
                    GpuTextureView gpuTextureView2 = RenderTargets.depth;

                    try {
                        RenderTargets.color = BoxEspMaskRenderer.this.maskTarget.getColorTextureView();
                        RenderTargets.depth = BoxEspMaskRenderer.this.maskTarget.getDepthTextureView();
                        MeshDrawUtil.drawLabeled(Pipelines.BOX_MASK, builtBuffer, "BoxEsp merged mask");
                    } finally {
                        RenderTargets.color = gpuTextureView;
                        RenderTargets.depth = gpuTextureView2;
                    }
                }
            }
        }

        public void finish() {
            if (this.dirty) {
                this.flush();

                try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                    FullscreenPass.composite(
                        Pipelines.BOX_MERGED_COMPOSITE,
                        Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView(),
                        BoxEspMaskRenderer.this.maskTarget.getColorTextureView(),
                        RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST),
                        this.color & 0xFF000000 | 16777215
                    );
                }

                this.dirty = false;
            }
        }

        @Override
        public void close() {
            this.allocator.close();
        }
    }
}
