package klodovka.daamky.client.render.world;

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
import java.util.List;
import java.util.OptionalDouble;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import klodovka.daamky.client.render.shader.Pipelines;

final class OptifineSkyRenderer {
    private static final GpuBuffer[] FACE_BUFFERS = createFaceBuffers();
    private static final float RIGHT_ANGLE = (float)Math.toRadians(90.0);

    private OptifineSkyRenderer() {
    }

    static void render(List<OptifineSkyLayer> optifineSkyLayers, float[] floats, float f, Level world) {
        int i = optifineSkyLayers.size();
        Minecraft minecraftClient = Minecraft.getInstance();
        AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer gpuBuffer = shapeIndexBuffer.getBuffer(36);
        GpuTextureView gpuTextureView = minecraftClient.gameRenderer.mainRenderTarget().getColorTextureView();
        GpuTextureView gpuTextureView2 = minecraftClient.gameRenderer.mainRenderTarget().getDepthTextureView();
        GpuBufferSlice[][] gpuBufferSliceses = new GpuBufferSlice[i][6];
        AbstractTexture[] abstractTextures = new AbstractTexture[i];

        for (int i2 = 0; i2 < i; i2++) {
            OptifineSkyLayer optifineSkyLayer = (OptifineSkyLayer)optifineSkyLayers.get(i2);
            abstractTextures[i2] = minecraftClient.getTextureManager().getTexture(optifineSkyLayer.texture);
            Vector4f vector4f = OptifineBlendMode.getColorMultiplier(optifineSkyLayer.blend, floats[i2]);
            Matrix4f matrix4f = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
            if (optifineSkyLayer.rotate) {
                matrix4f.rotate((float)Math.toRadians(getRotationAngle(optifineSkyLayer, f, world)), optifineSkyLayer.axis[0], optifineSkyLayer.axis[1], optifineSkyLayer.axis[2]);
            }

            Matrix4f matrix4f2 = matrix4f.rotateX(RIGHT_ANGLE).rotateZ(-RIGHT_ANGLE);

            for (int i3 = 0; i3 < 6; i3++) {
                Matrix4f matrix4f3 = rotateForFace(matrix4f2, i3);
                gpuBufferSliceses[i2][i3] = RenderSystem.getDynamicUniforms().writeTransform(matrix4f3, vector4f, new Vector3f(), new Matrix4f());
            }
        }

        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "Daamky optifine sky", gpuTextureView, Optional.empty(), gpuTextureView2, OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setIndexBuffer(gpuBuffer, shapeIndexBuffer.type());

            for (int i4 = 0; i4 < i; i4++) {
                RenderPipeline renderPipeline = Pipelines.OPTIFINE_SKY[((OptifineSkyLayer)optifineSkyLayers.get(i4)).blend];
                AbstractTexture abstractTexture = abstractTextures[i4];
                renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                renderPass.setUniform("Sampler0", abstractTexture.getTextureView(), abstractTexture.getSampler());

                for (int i5 = 0; i5 < 6; i5++) {
                    renderPass.setUniform("DynamicTransforms", gpuBufferSliceses[i4][i5]);
                    renderPass.setVertexBuffer(0, FACE_BUFFERS[i5].slice());
                    renderPass.drawIndexed(6, 1, 0, 0, 0);
                }
            }
        }
    }

    private static float getRotationAngle(OptifineSkyLayer optifineSkyLayer, float f, Level world) {
        float f2 = 0.0F;
        if (optifineSkyLayer.speed != Math.round(optifineSkyLayer.speed)) {
            long l = (world.getDefaultClockTime() + 18000L) / 24000L;
            double d = optifineSkyLayer.speed % 1.0F;
            f2 = (float)(l * d % 1.0);
        }

        return 360.0F * (f2 + f * optifineSkyLayer.speed);
    }

    private static Matrix4f rotateForFace(Matrix4f matrix4f, int i) {
        Matrix4f matrix4f2 = new Matrix4f(matrix4f);
        switch (i) {
            case 0:
                return matrix4f2.rotateX(-RIGHT_ANGLE);
            case 1:
                return matrix4f2.rotateX(RIGHT_ANGLE);
            case 2:
                return matrix4f2.rotateZ(2.0F * RIGHT_ANGLE);
            case 3:
                return matrix4f2.rotateZ(3.0F * RIGHT_ANGLE);
            case 4:
            default:
                return matrix4f2;
            case 5:
                return matrix4f2.rotateZ(RIGHT_ANGLE);
        }
    }

    private static GpuBuffer[] createFaceBuffers() {
        GpuBuffer[] gpuBuffers = new GpuBuffer[6];

        for (int i = 0; i < 6; i++) {
            float f = i % 3 / 3.0F;
            float f2 = i / 3 / 2.0F;
            gpuBuffers[i] = createFaceBuffer(f, f2);
        }

        return gpuBuffers;
    }

    private static GpuBuffer createFaceBuffer(float f, float f2) {
        float f3 = f + 0.33333334F;
        float f4 = f2 + 0.5F;

        try (ByteBufferBuilder bufferAllocator = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bufferBuilder.addVertex(-100.0F, -100.0F, -100.0F).setUv(f, f2).setColor(-1);
            bufferBuilder.addVertex(-100.0F, -100.0F, 100.0F).setUv(f, f4).setColor(-1);
            bufferBuilder.addVertex(100.0F, -100.0F, 100.0F).setUv(f3, f4).setColor(-1);
            bufferBuilder.addVertex(100.0F, -100.0F, -100.0F).setUv(f3, f2).setColor(-1);
            MeshData builtBuffer = bufferBuilder.buildOrThrow();

            try {
                return RenderSystem.getDevice().createBuffer(() -> "Daamky optifine sky face", 40, builtBuffer.vertexBuffer());
            } finally {
                builtBuffer.close();
            }
        }
    }
}
