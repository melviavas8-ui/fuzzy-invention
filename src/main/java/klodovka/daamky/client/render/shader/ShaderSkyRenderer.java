package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.OptionalDouble;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import klodovka.daamky.client.render.CustomSkyRenderer;

public final class ShaderSkyRenderer {
    private static final int[][] JITTER_OFFSETS = new int[][]{{0, 0}, {1, 1}, {1, 0}, {0, 1}};
    private static final GpuBuffer CUBE_BUFFER = createCubeBuffer();
    private static final Matrix4f projectionMatrix = new Matrix4f();
    private static final Matrix4f prevViewProjection = new Matrix4f();
    private static TextureTarget freshTarget;
    private static TextureTarget historyTarget;
    private static TextureTarget resolvedTarget;
    private static int frameIndex;
    private static int lastType;
    private static int lastQuality;
    private static long lastRenderNanos;
    private static boolean historyValid;

    private ShaderSkyRenderer() {
    }

    public static void setProjectionMatrix(Matrix4fc matrix4fc) {
        projectionMatrix.set(matrix4fc);
    }

    public static void render(int i, int i2, float f, float f2, int i3) {
        RenderTarget framebuffer = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int i4 = Math.max(1, framebuffer.width);
        int i5 = Math.max(1, framebuffer.height);
        int i6 = (i4 + 1) / 2;
        int i7 = (i5 + 1) / 2;
        long l = System.nanoTime();
        boolean flag = historyTarget == null
            || historyTarget.width != i4
            || historyTarget.height != i5
            || i != lastType
            || i3 != lastQuality
            || l - lastRenderNanos > 250000000L;
        if (flag) {
            historyValid = false;
        }

        freshTarget = ensureTarget(freshTarget, "daamky_sky_fresh", i6, i7);
        historyTarget = ensureTarget(historyTarget, "daamky_sky_history", i4, i5);
        resolvedTarget = ensureTarget(resolvedTarget, "daamky_sky_resolved", i4, i5);
        boolean flag2 = GlStateSnapshot.isOpenGl();
        int[] ints = JITTER_OFFSETS[frameIndex & 3];
        float f3 = (i4 * 0.5F + 0.5F - ints[0]) / i6 - 1.0F;
        float f4 = (i5 * 0.5F + 0.5F - ints[1]) / i7 - 1.0F;
        float f5 = (float)(l % 1000000000000L / 1.0E9);
        Vector4f vector4f = ARGB.vector4fFromARGB32(i2);
        float f6 = Math.max(0.0F, f);
        int i8 = Math.max(1, Math.min(i3, 4));
        float f7 = flag2 ? 0.0F : 1.0F;
        float f8 = historyValid ? 1.0F : 0.0F;
        GpuBufferSlice gpuBufferSlice = SkyUniformStorage.write(
            new SkyUniforms(
                f5,
                i,
                f6,
                f2,
                i8,
                vector4f.x,
                vector4f.y,
                vector4f.z,
                prevViewProjection,
                i4 / (2.0F * i6),
                i5 / (2.0F * i7),
                f3,
                flag2 ? f4 : -f4,
                ints[0],
                ints[1],
                f7,
                f8,
                0.5F
            )
        );
        GpuBufferSlice gpuBufferSlice2 = SkyUniformStorage.write(
            new SkyUniforms(
                f5, i, f6, f2, i8, vector4f.x, vector4f.y, vector4f.z, prevViewProjection, 1.0F, 1.0F, 0.0F, 0.0F, ints[0], ints[1], f7, f8, 1.0F
            )
        );
        GpuBufferSlice gpuBufferSlice3 = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), vector4f, new Vector3f(), new Matrix4f());
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        GpuSampler gpuSampler2 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        drawPass(flag2 ? Pipelines.SKY_FRESH : Pipelines.SKY_FRESH_VK, freshTarget.getColorTextureView(), null, gpuBufferSlice, gpuBufferSlice3, "sky fresh", renderPass -> {});
        drawPass(Pipelines.SKY_RESOLVE, resolvedTarget.getColorTextureView(), null, gpuBufferSlice2, gpuBufferSlice3, "sky resolve", renderPass2 -> {
            renderPass2.setUniform("Sampler0", freshTarget.getColorTextureView(), gpuSampler2);
            renderPass2.setUniform("Sampler1", historyTarget.getColorTextureView(), gpuSampler2);
        });
        drawPass(
            Pipelines.SKY_COMPOSITE,
            framebuffer.getColorTextureView(),
            framebuffer.getDepthTextureView(),
            gpuBufferSlice2,
            gpuBufferSlice3,
            "sky composite",
            renderPass3 -> renderPass3.setUniform("Sampler0", resolvedTarget.getColorTextureView(), gpuSampler)
        );
        TextureTarget simpleFramebuffer = historyTarget;
        historyTarget = resolvedTarget;
        resolvedTarget = simpleFramebuffer;
        prevViewProjection.set(projectionMatrix).mul(RenderSystem.getModelViewMatrixCopy());
        lastType = i;
        lastQuality = i3;
        lastRenderNanos = l;
        historyValid = true;
        frameIndex++;
    }

    public static void releaseIfIdle() {
        if (freshTarget != null && System.nanoTime() - lastRenderNanos > 2000000000L) {
            release();
        }
    }

    public static void release() {
        if (freshTarget != null) {
            freshTarget.destroyBuffers();
        }

        if (historyTarget != null) {
            historyTarget.destroyBuffers();
        }

        if (resolvedTarget != null) {
            resolvedTarget.destroyBuffers();
        }

        freshTarget = null;
        historyTarget = null;
        resolvedTarget = null;
        historyValid = false;
    }

    private static void drawPass(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuBufferSlice gpuBufferSlice, GpuBufferSlice gpuBufferSlice2, String string, Consumer<RenderPass> consumer
    ) {
        AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer gpuBuffer = shapeIndexBuffer.getBuffer(36);

        try (RenderPass renderPass = gpuTextureView2 == null
                ? RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Daamky " + string, gpuTextureView, Optional.empty())
                : RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(() -> "Daamky " + string, gpuTextureView, Optional.empty(), gpuTextureView2, OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("SadnesSky", gpuBufferSlice);
            renderPass.setUniform("DynamicTransforms", gpuBufferSlice2);
            consumer.accept(renderPass);
            renderPass.setIndexBuffer(gpuBuffer, shapeIndexBuffer.type());
            renderPass.setVertexBuffer(0, CUBE_BUFFER.slice());
            renderPass.drawIndexed(36, 1, 0, 0, 0);
        }
    }

    private static TextureTarget ensureTarget(TextureTarget simpleFramebuffer, String string, int i, int i2) {
        if (simpleFramebuffer == null) {
            return new TextureTarget(string, i, i2, GpuFormat.RGBA8_UNORM, null);
        }

        if (simpleFramebuffer.width != i || simpleFramebuffer.height != i2) {
            simpleFramebuffer.resize(i, i2);
        }

        return simpleFramebuffer;
    }

    private static GpuBuffer createCubeBuffer() {
        try (ByteBufferBuilder bufferAllocator = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float[][] floatses = new float[][]{{-100.0F, -100.0F}, {-100.0F, 100.0F}, {100.0F, 100.0F}, {100.0F, -100.0F}};
            Vector3f vector3f = new Vector3f();

            for (int i = 0; i < 6; i++) {
                Matrix4f matrix4f = new Matrix4f();
                CustomSkyRenderer.applyFaceRotation(matrix4f, i, 0.0F);

                for (float[] floats : floatses) {
                    matrix4f.transformPosition(floats[0], -100.0F, floats[1], vector3f);
                    bufferBuilder.addVertex(vector3f.x, vector3f.y, vector3f.z).setUv(0.0F, 0.0F).setColor(-1);
                }
            }

            MeshData builtBuffer = bufferBuilder.buildOrThrow();

            try {
                return RenderSystem.getDevice().createBuffer(() -> "Daamky sky shader cube", 40, builtBuffer.vertexBuffer());
            } finally {
                builtBuffer.close();
            }
        }
    }
}
