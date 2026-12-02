package klodovka.daamky.client.render;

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
import java.util.OptionalDouble;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import klodovka.daamky.client.render.shader.ShaderSkyRenderer;

public final class CustomSkyRenderer {
    private static final GpuBuffer[] FACE_BUFFERS = createFaceBuffers();
    private static int pendingShaderType;
    private static int pendingColor;
    private static float pendingBrightness;
    private static float pendingRotation;
    private static int pendingQuality;

    private CustomSkyRenderer() {
    }

    public static void renderTextured(Identifier identifier, int i, float f, float f2) {
        if (identifier != null) {
            AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
            AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer gpuBuffer = shapeIndexBuffer.getBuffer(36);
            GpuTextureView gpuTextureView = Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView();
            GpuTextureView gpuTextureView2 = Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTextureView();
            Vector4f vector4f = ARGB.vector4fFromARGB32(i);
            float f3 = Math.max(0.0F, f);
            vector4f.x *= f3;
            vector4f.y *= f3;
            vector4f.z *= f3;
            GpuBufferSlice[] gpuBufferSlices = new GpuBufferSlice[6];

            for (int i2 = 0; i2 < 6; i2++) {
                Matrix4f matrix4f = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
                applyFaceRotation(matrix4f, i2, f2);
                gpuBufferSlices[i2] = RenderSystem.getDynamicUniforms().writeTransform(matrix4f, vector4f, new Vector3f(), new Matrix4f());
            }

            RenderPipeline renderPipeline = RenderPipelines.END_SKY;

            try (RenderPass renderPass = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(() -> "Daamky custom sky", gpuTextureView, Optional.empty(), gpuTextureView2, OptionalDouble.empty())) {
                renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setUniform("Sampler0", abstractTexture.getTextureView(), abstractTexture.getSampler());
                renderPass.setIndexBuffer(gpuBuffer, shapeIndexBuffer.type());

                for (int i3 = 0; i3 < 6; i3++) {
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlices[i3]);
                    renderPass.setVertexBuffer(0, FACE_BUFFERS[i3].slice());
                    renderPass.drawIndexed(6, 1, 0, 0, 0);
                }
            }
        }
    }

    public static void queueShaderSky(int i, int i2, float f, float f2, int i3) {
        pendingShaderType = i;
        pendingColor = i2;
        pendingBrightness = f;
        pendingRotation = f2;
        pendingQuality = i3;
    }

    public static void flushShaderSky() {
        if (pendingShaderType <= 0) {
            ShaderSkyRenderer.releaseIfIdle();
        } else {
            ShaderSkyRenderer.render(pendingShaderType, pendingColor, pendingBrightness, pendingRotation, pendingQuality);
            pendingShaderType = 0;
        }
    }

    public static void applyFaceRotation(Matrix4f matrix4f, int i, float f) {
        label37: {
            label36: {
                label35: {
                    matrix4f.rotateY((float)Math.toRadians(f));
                    label30:
                    switch (i) {
                        case 1:
                            matrix4f.rotateX((float)Math.toRadians(90.0));
                            switch (i) {
                                case 2:
                                    break;
                                case 3:
                                    break label30;
                                case 4:
                                    break label35;
                                case 5:
                                    break label37;
                                default:
                                    return;
                            }
                        case 2:
                            matrix4f.rotateX((float)Math.toRadians(-90.0)).rotateY((float)Math.toRadians(180.0));
                            switch (i) {
                                case 3:
                                    break;
                                case 4:
                                    break label35;
                                case 5:
                                    break label37;
                                default:
                                    return;
                            }
                        case 3:
                            break;
                        case 4:
                            break label35;
                        case 5:
                            break label37;
                        default:
                            return;
                    }

                    matrix4f.rotateX((float)Math.toRadians(180.0));
                    if (i != 4) {
                        break label36;
                    }
                }

                matrix4f.rotateZ((float)Math.toRadians(90.0)).rotateY((float)Math.toRadians(-90.0));
            }

            if (i != 5) {
                return;
            }
        }

        matrix4f.rotateZ((float)Math.toRadians(-90.0)).rotateY((float)Math.toRadians(90.0));
    }

    private static GpuBuffer[] createFaceBuffers() {
        return new GpuBuffer[]{
            createFaceBuffer(0.0F, 0.0F, 0.33333334F, 0.5F),
            createFaceBuffer(0.33333334F, 0.5F, 0.6666667F, 1.0F),
            createFaceBuffer(0.6666667F, 0.0F, 1.0F, 0.5F),
            createFaceBuffer(0.33333334F, 0.0F, 0.6666667F, 0.5F),
            createFaceBuffer(0.6666667F, 0.5F, 1.0F, 1.0F),
            createFaceBuffer(0.0F, 0.5F, 0.33333334F, 1.0F)
        };
    }

    private static GpuBuffer createFaceBuffer(float f, float f2, float f3, float f4) {
        try (ByteBufferBuilder bufferAllocator = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bufferBuilder.addVertex(-100.0F, -100.0F, -100.0F).setUv(f, f2).setColor(-1);
            bufferBuilder.addVertex(-100.0F, -100.0F, 100.0F).setUv(f, f4).setColor(-1);
            bufferBuilder.addVertex(100.0F, -100.0F, 100.0F).setUv(f3, f4).setColor(-1);
            bufferBuilder.addVertex(100.0F, -100.0F, -100.0F).setUv(f3, f2).setColor(-1);
            MeshData builtBuffer = bufferBuilder.buildOrThrow();

            try {
                return RenderSystem.getDevice().createBuffer(() -> "Daamky custom sky face buffer", 40, builtBuffer.vertexBuffer());
            } finally {
                builtBuffer.close();
            }
        }
    }
}
