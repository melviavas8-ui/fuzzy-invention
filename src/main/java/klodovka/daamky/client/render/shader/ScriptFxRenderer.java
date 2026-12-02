package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import klodovka.daamky.client.render.MeshDrawUtil;

public final class ScriptFxRenderer {
    private static final ByteBufferBuilder BUFFER = new ByteBufferBuilder(256) {
        @Override
        public void close() {
            this.discard();
        }
    };
    private static final long START_NANOS = System.nanoTime();

    private ScriptFxRenderer() {
    }

    public static void renderBillboard(
        PoseStack matrixStack,
        RenderPipeline renderPipeline,
        double d,
        double d2,
        double d3,
        float f,
        int i,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6
    ) {
        if (renderPipeline != null && !(f <= 0.0F)) {
            Minecraft minecraftClient = Minecraft.getInstance();
            Camera camera = minecraftClient.gameRenderer.mainCamera();
            if (camera != null) {
                Vec3 vec3d = camera.position();
                float f7 = (float)(d - vec3d.x);
                float f8 = (float)(d2 - vec3d.y);
                float f9 = (float)(d3 - vec3d.z);
                Vector3f vector3f = new Vector3f(1.0F, 0.0F, 0.0F).rotate(camera.rotation());
                Vector3f vector3f2 = new Vector3f(0.0F, 1.0F, 0.0F).rotate(camera.rotation());
                float f10 = f * 0.5F;
                vector3f.mul(f10);
                vector3f2.mul(f10);
                Matrix4f matrix4f = matrixStack.last().pose();

                try (ByteBufferBuilder bufferAllocator = BUFFER) {
                    BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    putVertex(bufferBuilder, matrix4f, f7, f8, f9, vector3f, vector3f2, -1.0F, 1.0F, 0.0F, 1.0F, i);
                    putVertex(bufferBuilder, matrix4f, f7, f8, f9, vector3f, vector3f2, -1.0F, -1.0F, 0.0F, 0.0F, i);
                    putVertex(bufferBuilder, matrix4f, f7, f8, f9, vector3f, vector3f2, 1.0F, -1.0F, 1.0F, 0.0F, i);
                    putVertex(bufferBuilder, matrix4f, f7, f8, f9, vector3f, vector3f2, 1.0F, 1.0F, 1.0F, 1.0F, i);
                    MeshData builtBuffer = bufferBuilder.build();
                    if (builtBuffer == null) {
                        return;
                    }

                    GpuBufferSlice gpuBufferSlice = ScriptFxUniformStorage.write(new ScriptFxUniforms(f2, f, f3, f4, f5, f6, 0.0F, 0.0F));
                    MeshDrawUtil.drawWithUniform(renderPipeline, builtBuffer, "daamky script fx", "SadnesScriptFx", gpuBufferSlice);
                }
            }
        }
    }

    private static void putVertex(
        BufferBuilder bufferBuilder,
        Matrix4f matrix4f,
        float f,
        float f2,
        float f3,
        Vector3f vector3f,
        Vector3f vector3f2,
        float f4,
        float f5,
        float f6,
        float f7,
        int i
    ) {
        bufferBuilder.addVertex(matrix4f, f + vector3f.x * f4 + vector3f2.x * f5, f2 + vector3f.y * f4 + vector3f2.y * f5, f3 + vector3f.z * f4 + vector3f2.z * f5)
            .setUv(f6, f7)
            .setColor(i);
    }

    public static float getTime() {
        return (float)((System.nanoTime() - START_NANOS) / 1.0E9);
    }
}
