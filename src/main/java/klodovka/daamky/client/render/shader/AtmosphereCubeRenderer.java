package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Optional;
import java.util.function.Consumer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public final class AtmosphereCubeRenderer {
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final int INDEX_COUNT = 36;
    private static GpuBuffer cubeBuffer;

    private AtmosphereCubeRenderer() {
    }

    public static void draw(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, Optional<Vector4fc> optional, GpuBufferSlice gpuBufferSlice, Matrix4fc matrix4fc, String string, Consumer<RenderPass> consumer
    ) {
        GpuBuffer gpuBuffer = getCubeBuffer();
        AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(36);
        GpuBufferSlice gpuBufferSlice2 = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(matrix4fc), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Daamky " + string, gpuTextureView, optional)) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", gpuBufferSlice2);
            renderPass.setUniform("SadnesAmbiencePost", gpuBufferSlice);
            consumer.accept(renderPass);
            renderPass.setVertexBuffer(0, gpuBuffer.slice());
            renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
            renderPass.drawIndexed(36, 1, 0, 0, 0);
        }
    }

    public static void close() {
        if (cubeBuffer != null) {
            cubeBuffer.close();
            cubeBuffer = null;
        }
    }

    private static GpuBuffer getCubeBuffer() {
        if (cubeBuffer != null && !cubeBuffer.isClosed()) {
            return cubeBuffer;
        }

        try (ByteBufferBuilder bufferAllocator = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
            addQuad(bufferBuilder, -1.0F, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F);
            addQuad(bufferBuilder, 1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
            addQuad(bufferBuilder, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, -1.0F, -1.0F, 1.0F, -1.0F, -1.0F, 1.0F, 1.0F);
            addQuad(bufferBuilder, 1.0F, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, -1.0F);
            addQuad(bufferBuilder, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F);
            addQuad(bufferBuilder, -1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, -1.0F, -1.0F, -1.0F, -1.0F);
            MeshData builtBuffer = bufferBuilder.buildOrThrow();

            try {
                cubeBuffer = RenderSystem.getDevice().createBuffer(() -> "Daamky atmosphere cube", 40, builtBuffer.vertexBuffer());
            } finally {
                builtBuffer.close();
            }
        }

        return cubeBuffer;
    }

    private static void addQuad(
        BufferBuilder bufferBuilder,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6,
        float f7,
        float f8,
        float f9,
        float f10,
        float f11,
        float f12
    ) {
        bufferBuilder.addVertex(f, f2, f3);
        bufferBuilder.addVertex(f4, f5, f6);
        bufferBuilder.addVertex(f7, f8, f9);
        bufferBuilder.addVertex(f10, f11, f12);
    }
}
