package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Optional;
import org.lwjgl.opengl.GL11;
import org.joml.Vector4f;

public final class FullscreenPass {
    private static final ByteBufferBuilder QUAD_ALLOCATOR = new ByteBufferBuilder(256) {
        @Override
        public void close() {
            this.discard();
        }
    };

    private FullscreenPass() {
    }

    public static FullscreenPass.RenderStateGuard guardState() {
        return new FullscreenPass.RenderStateGuard();
    }

    public static void blitGuarded(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, float f) {
        try (FullscreenPass.RenderStateGuard renderStateGuard = guardState()) {
            blitUnflipped(renderPipeline, framebuffer, gpuTextureView, gpuSampler, f);
        }
    }

    private static float getTopV() {
        return GlStateSnapshot.isOpenGl() ? 1.0F : 0.0F;
    }

    private static float getNonGlFlag() {
        return GlStateSnapshot.isOpenGl() ? 0.0F : 1.0F;
    }

    public static void copyTexture(RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        GpuBufferSlice gpuBufferSlice = BlurRectUniformStorage.write(new BlurRectUniforms(0.0F, 0.0F, 1.0F, 1.0F, 0.0F));
        blitWithUniforms(Pipelines.CLAMP_COPY, framebuffer, gpuTextureView, gpuSampler, gpuBufferSlice);
    }

    public static void blitUnflipped(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, float f) {
        blitQuad(renderPipeline, framebuffer, gpuTextureView, gpuSampler, f, 1.0F);
    }

    public static void blit(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, float f) {
        blitQuad(renderPipeline, framebuffer, gpuTextureView, gpuSampler, f, getTopV());
    }

    private static void blitQuad(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, float f, float f2) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f3 = 1.0F - f2;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f2).setLineWidth(f);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f3).setLineWidth(f);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f3).setLineWidth(f);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f2).setLineWidth(f);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                drawFullscreenPipeline(renderPipeline, framebuffer, gpuTextureView, gpuSampler, builtBuffer, null);
            }
        }
    }

    public static void drawMotionBlur(
        RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, GpuSampler gpuSampler2, GpuBufferSlice gpuBufferSlice
    ) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuTextureView2 != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f = getTopV();
                float f2 = 1.0F - f;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f).setLineWidth(0.0F);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f).setLineWidth(0.0F);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky motion blur vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky motion blur", framebuffer.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView2, gpuSampler2);
                    renderPass.setUniform("SadnesMotionBlur", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void drawAmbiencePass(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, GpuBufferSlice gpuBufferSlice) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuSampler != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                MeshData builtBuffer = buildFullscreenQuad(bufferAllocator, 0.0F);
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky ambience pass vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky ambience pass", framebuffer.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("SadnesAmbiencePost", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void drawAmbienceDepthBlur(
        RenderPipeline renderPipeline,
        RenderTarget framebuffer,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        GpuSampler gpuSampler2,
        GpuBufferSlice gpuBufferSlice
    ) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null && gpuSampler2 != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                MeshData builtBuffer = buildFullscreenQuad(bufferAllocator, 0.0F);
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky ambience depth blur vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky ambience depth blur", framebuffer.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView2, gpuSampler2);
                    renderPass.setUniform("Sampler2", gpuTextureView3, gpuSampler2);
                    renderPass.setUniform("SadnesAmbiencePost", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void drawAmbienceReflection(
        RenderPipeline renderPipeline,
        RenderTarget framebuffer,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        GpuSampler gpuSampler2,
        GpuBufferSlice gpuBufferSlice
    ) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null && gpuSampler2 != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                MeshData builtBuffer = buildFullscreenQuad(bufferAllocator, 0.0F);
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky ambience reflection vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky ambience reflection", framebuffer.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView2, gpuSampler2);
                    renderPass.setUniform("Sampler2", gpuTextureView3, gpuSampler2);
                    renderPass.setUniform("SadnesAmbiencePost", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void drawAmbienceDepthPass(
        RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, GpuSampler gpuSampler2, GpuBufferSlice gpuBufferSlice, float f
    ) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuTextureView2 != null && gpuSampler != null && gpuSampler2 != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                MeshData builtBuffer = buildFullscreenQuad(bufferAllocator, f);
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky ambience depth pass vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky ambience depth pass", framebuffer.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView2, gpuSampler2);
                    renderPass.setUniform("SadnesAmbiencePost", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    private static MeshData buildFullscreenQuad(ByteBufferBuilder bufferAllocator, float f) {
        BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
        bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F).setLineWidth(f);
        bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F).setLineWidth(f);
        bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F).setLineWidth(f);
        bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F).setLineWidth(f);
        return bufferBuilder.build();
    }

    public static void drawGenerative(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuBufferSlice gpuBufferSlice, String string) {
        if (renderPipeline != null && framebuffer != null && gpuBufferSlice != null && string != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f = getTopV();
                float f2 = 1.0F - f;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f).setLineWidth(0.0F);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f).setLineWidth(0.0F);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky generative vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (
                    FullscreenPass.RenderStateGuard renderStateGuard = guardState();
                    RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky generative", framebuffer.getColorTextureView(), Optional.empty());
                ) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform(string, gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void blitWithUniformsUnflipped(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, GpuBufferSlice gpuBufferSlice) {
        blitWithUniformsQuad(renderPipeline, framebuffer, gpuTextureView, gpuSampler, gpuBufferSlice, 1.0F);
    }

    public static void blitWithUniforms(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, GpuBufferSlice gpuBufferSlice) {
        blitWithUniformsQuad(renderPipeline, framebuffer, gpuTextureView, gpuSampler, gpuBufferSlice, getTopV());
    }

    private static void blitWithUniformsQuad(RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, GpuBufferSlice gpuBufferSlice, float f) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuSampler != null && gpuBufferSlice != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f2 = 1.0F - f;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f).setLineWidth(0.0F);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f2).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f).setLineWidth(0.0F);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                drawFullscreenPipeline(renderPipeline, framebuffer, gpuTextureView, gpuSampler, builtBuffer, gpuBufferSlice);
            }
        }
    }

    public static void drawGlowComposite(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, GpuSampler gpuSampler, int i) {
        drawGlowCompositeWithFlame(renderPipeline, gpuTextureView, gpuTextureView2, gpuTextureView3, gpuSampler, i, null);
    }

    public static void drawGlowCompositeWithFlame(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, GpuSampler gpuSampler, int i, Float floatValue
    ) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null) {
            GpuBufferSlice gpuBufferSlice = floatValue == null ? null : FlameUniformStorage.write(new FlameUniforms(floatValue, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
            drawColoredComposite(renderPipeline, gpuTextureView, gpuTextureView2, gpuTextureView3, gpuSampler, i, gpuBufferSlice, "daamky glow composite");
        }
    }

    public static void drawDischargeShell(
        RenderPipeline renderPipeline,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        int i,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6,
        float f7,
        float f8,
        float f9,
        float f10
    ) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null) {
            GpuBufferSlice gpuBufferSlice = FlameUniformStorage.write(
                new FlameUniforms(f, f2, f3, f4, f5, f6, f7, f8, getNonGlFlag(), f9, f10)
            );
            drawColoredComposite(renderPipeline, gpuTextureView, gpuTextureView2, gpuTextureView3, gpuSampler, i, gpuBufferSlice, "daamky discharge shell");
        }
    }

    private static void drawColoredComposite(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, GpuSampler gpuSampler, int i, GpuBufferSlice gpuBufferSlice, String string
    ) {
        drawColoredCompositeQuad(renderPipeline, gpuTextureView, gpuTextureView2, gpuTextureView3, gpuSampler, i, gpuBufferSlice, string, 1.0F);
    }

    public static void drawTemporalComposite(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, GpuSampler gpuSampler, int i) {
        drawColoredCompositeQuad(renderPipeline, gpuTextureView, gpuTextureView2, gpuTextureView3, gpuSampler, i, null, "daamky temporal composite", getTopV());
    }

    private static void drawColoredCompositeQuad(
        RenderPipeline renderPipeline,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        int i,
        GpuBufferSlice gpuBufferSlice,
        String string,
        float f
    ) {
        try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
            float f2 = 1.0F - f;
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f).setColor(i);
            bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f2).setColor(i);
            bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f2).setColor(i);
            bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f).setColor(i);
            MeshData builtBuffer = bufferBuilder.build();
            if (builtBuffer == null) {
                return;
            }

            GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> string + " vbo", builtBuffer.vertexBuffer());
            AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
            GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
            GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

            try {
                MeshData builtBuffer2 = builtBuffer;

                try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> string, gpuTextureView, Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView3, gpuSampler);
                    if (gpuBufferSlice != null) {
                        renderPass.setUniform("SadnesFlame", gpuBufferSlice);
                    }

                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            } finally {
                glStateSnapshot.restore();
            }
        }
    }

    public static void drawScriptGlow(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuTextureView gpuTextureView3, GpuTextureView gpuTextureView4, GpuSampler gpuSampler, int i, GpuBufferSlice gpuBufferSlice
    ) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuTextureView4 != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F).setColor(i);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F).setColor(i);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F).setColor(i);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F).setColor(i);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky script glow vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

                try {
                    MeshData builtBuffer2 = builtBuffer;

                    try (RenderPass renderPass = RenderSystem.getDevice()
                            .createCommandEncoder()
                            .createRenderPass(() -> "daamky script glow", gpuTextureView, Optional.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                        renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                        renderPass.setUniform("Sampler1", gpuTextureView3, gpuSampler);
                        renderPass.setUniform("Sampler2", gpuTextureView4, gpuSampler);
                        renderPass.setUniform("SadnesScriptFx", gpuBufferSlice);
                        renderPass.setVertexBuffer(0, gpuBuffer.slice());
                        renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                        renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                    } catch (Throwable throwable) {
                        if (builtBuffer2 != null) {
                            try {
                                builtBuffer2.close();
                            } catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }

                        throw throwable;
                    }

                    if (builtBuffer != null) {
                        builtBuffer.close();
                    }
                } finally {
                    glStateSnapshot.restore();
                }
            }
        }
    }

    public static void drawRimComposite(
        RenderPipeline renderPipeline,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        int i,
        float f,
        float f2,
        float f3,
        float f4,
        float f5,
        float f6
    ) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F - f5, 1.0F - f6).setColor(i);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F - f5, 0.0F - f6).setColor(i);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F - f5, 0.0F - f6).setColor(i);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F - f5, 1.0F - f6).setColor(i);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBufferSlice gpuBufferSlice = FlameUniformStorage.write(new FlameUniforms(f, f2, 0.0F, 0.0F, 0.0F, f3, f4, 0.0F, getNonGlFlag()));
                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky rim composite vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

                try {
                    MeshData builtBuffer2 = builtBuffer;

                    try (RenderPass renderPass = RenderSystem.getDevice()
                            .createCommandEncoder()
                            .createRenderPass(() -> "daamky rim composite", gpuTextureView, Optional.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                        renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                        renderPass.setUniform("Sampler1", gpuTextureView3, gpuSampler);
                        renderPass.setUniform("SadnesFlame", gpuBufferSlice);
                        renderPass.setVertexBuffer(0, gpuBuffer.slice());
                        renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                        renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                    } catch (Throwable throwable) {
                        if (builtBuffer2 != null) {
                            try {
                                builtBuffer2.close();
                            } catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }

                        throw throwable;
                    }

                    if (builtBuffer != null) {
                        builtBuffer.close();
                    }
                } finally {
                    glStateSnapshot.restore();
                }
            }
        }
    }

    public static void drawHandSweep(
        RenderPipeline renderPipeline,
        GpuTextureView gpuTextureView,
        GpuTextureView gpuTextureView2,
        GpuTextureView gpuTextureView3,
        GpuSampler gpuSampler,
        int i,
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
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuTextureView3 != null && gpuSampler != null) {
            if (!(f11 <= f9) && !(f12 <= f10)) {
                try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                    float f13 = f9 * 2.0F - 1.0F;
                    float f14 = f11 * 2.0F - 1.0F;
                    float f15 = f10 * 2.0F - 1.0F;
                    float f16 = f12 * 2.0F - 1.0F;
                    BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    bufferBuilder.addVertex(f13, f16, 0.0F).setUv(f9, f12).setColor(i);
                    bufferBuilder.addVertex(f13, f15, 0.0F).setUv(f9, f10).setColor(i);
                    bufferBuilder.addVertex(f14, f15, 0.0F).setUv(f11, f10).setColor(i);
                    bufferBuilder.addVertex(f14, f16, 0.0F).setUv(f11, f12).setColor(i);
                    MeshData builtBuffer = bufferBuilder.build();
                    if (builtBuffer == null) {
                        return;
                    }

                    GpuBufferSlice gpuBufferSlice = FlameUniformStorage.write(new FlameUniforms(f, f2, f3, f4, f5, f6, f7, f8, getNonGlFlag()));
                    GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky hand sweep vbo", builtBuffer.vertexBuffer());
                    AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                    GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                    GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

                    try {
                        MeshData builtBuffer2 = builtBuffer;

                        try (RenderPass renderPass = RenderSystem.getDevice()
                                .createCommandEncoder()
                                .createRenderPass(() -> "daamky hand sweep", gpuTextureView, Optional.empty())) {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                            renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                            renderPass.setUniform("Sampler1", gpuTextureView3, gpuSampler);
                            renderPass.setUniform("SadnesFlame", gpuBufferSlice);
                            renderPass.setVertexBuffer(0, gpuBuffer.slice());
                            renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                            renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                        } catch (Throwable throwable) {
                            if (builtBuffer2 != null) {
                                try {
                                    builtBuffer2.close();
                                } catch (Throwable throwable2) {
                                    throwable.addSuppressed(throwable2);
                                }
                            }

                            throw throwable;
                        }

                        if (builtBuffer != null) {
                            builtBuffer.close();
                        }
                    } finally {
                        glStateSnapshot.restore();
                    }
                }
            }
        }
    }

    public static void compositeUnflipped(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, int i) {
        compositeQuad(renderPipeline, gpuTextureView, gpuTextureView2, gpuSampler, i, 1.0F);
    }

    public static void composite(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, int i) {
        compositeQuad(renderPipeline, gpuTextureView, gpuTextureView2, gpuSampler, i, getTopV());
    }

    private static void compositeQuad(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, int i, float f) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f2 = 1.0F - f;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f).setColor(i);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f2).setColor(i);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f2).setColor(i);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f).setColor(i);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky composite vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

                try {
                    MeshData builtBuffer2 = builtBuffer;

                    try (RenderPass renderPass = RenderSystem.getDevice()
                            .createCommandEncoder()
                            .createRenderPass(() -> "daamky composite", gpuTextureView, Optional.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                        renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                        renderPass.setVertexBuffer(0, gpuBuffer.slice());
                        renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                        renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                    } catch (Throwable throwable) {
                        if (builtBuffer2 != null) {
                            try {
                                builtBuffer2.close();
                            } catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }

                        throw throwable;
                    }

                    if (builtBuffer != null) {
                        builtBuffer.close();
                    }
                } finally {
                    glStateSnapshot.restore();
                }
            }
        }
    }

    public static void drawFlameAdvect(
        RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, float f, float f2, float f3
    ) {
        if (renderPipeline != null && framebuffer != null && gpuTextureView != null && gpuTextureView2 != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                float f4 = getTopV();
                float f5 = 1.0F - f4;
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, CustomVertexFormats.POSITION_TEX_LINE_WIDTH);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, f4).setLineWidth(0.0F);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, f5).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, f5).setLineWidth(0.0F);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, f4).setLineWidth(0.0F);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBufferSlice gpuBufferSlice = FlameUniformStorage.write(new FlameUniforms(0.0F, 0.0F, 0.0F, f, 0.0F, f2, f3, 0.0F, 0.0F));
                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky flame advect vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                MeshData builtBuffer2 = builtBuffer;

                try (
                    FullscreenPass.RenderStateGuard renderStateGuard = guardState();
                    RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "daamky flame advect", framebuffer.getColorTextureView(), Optional.empty());
                ) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                    renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
                    renderPass.setUniform("Sampler1", gpuTextureView2, gpuSampler);
                    renderPass.setUniform("SadnesFlame", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer.slice());
                    renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                    renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                } catch (Throwable throwable) {
                    if (builtBuffer2 != null) {
                        try {
                            builtBuffer2.close();
                        } catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }

                    throw throwable;
                }

                if (builtBuffer != null) {
                    builtBuffer.close();
                }
            }
        }
    }

    public static void drawFlameComposite(
        RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, GpuSampler gpuSampler, int i, float f, float f2, float f3, float f4, float f5
    ) {
        if (renderPipeline != null && gpuTextureView != null && gpuTextureView2 != null && gpuSampler != null) {
            try (ByteBufferBuilder bufferAllocator = QUAD_ALLOCATOR) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F).setColor(i);
                bufferBuilder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F).setColor(i);
                bufferBuilder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F).setColor(i);
                bufferBuilder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F).setColor(i);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer == null) {
                    return;
                }

                GpuBufferSlice gpuBufferSlice = FlameUniformStorage.write(new FlameUniforms(f, f2, f3, 0.0F, f4, 0.0F, 0.0F, f5, 0.0F));
                GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky flame composite vbo", builtBuffer.vertexBuffer());
                AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
                GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
                GlStateSnapshot glStateSnapshot = GlStateSnapshot.capture();

                try {
                    MeshData builtBuffer2 = builtBuffer;

                    try (RenderPass renderPass = RenderSystem.getDevice()
                            .createCommandEncoder()
                            .createRenderPass(() -> "daamky flame composite", gpuTextureView, Optional.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                        renderPass.setUniform("Sampler0", gpuTextureView2, gpuSampler);
                        renderPass.setUniform("SadnesFlame", gpuBufferSlice);
                        renderPass.setVertexBuffer(0, gpuBuffer.slice());
                        renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
                        renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
                    } catch (Throwable throwable) {
                        if (builtBuffer2 != null) {
                            try {
                                builtBuffer2.close();
                            } catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }

                        throw throwable;
                    }

                    if (builtBuffer != null) {
                        builtBuffer.close();
                    }
                } finally {
                    glStateSnapshot.restore();
                }
            }
        }
    }

    private static void drawFullscreenPipeline(
        RenderPipeline renderPipeline, RenderTarget framebuffer, GpuTextureView gpuTextureView, GpuSampler gpuSampler, MeshData builtBuffer, GpuBufferSlice gpuBufferSlice
    ) {
        GpuBuffer gpuBuffer = FrameBufferPool.createBuffer(() -> "daamky fullscreen pipeline vbo", builtBuffer.vertexBuffer());
        AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(builtBuffer.drawState().primitiveTopology());
        GpuBuffer gpuBuffer2 = shapeIndexBuffer.getBuffer(builtBuffer.drawState().indexCount());
        MeshData builtBuffer2 = builtBuffer;

        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "daamky fullscreen pipeline", framebuffer.getColorTextureView(), Optional.of(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F)))) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            renderPass.setUniform("Sampler0", gpuTextureView, gpuSampler);
            if (gpuBufferSlice != null) {
                renderPass.setUniform("SadnesBlurRect", gpuBufferSlice);
            }

            renderPass.setVertexBuffer(0, gpuBuffer.slice());
            renderPass.setIndexBuffer(gpuBuffer2, shapeIndexBuffer.type());
            renderPass.drawIndexed(builtBuffer.drawState().indexCount(), 1, 0, 0, 0);
        } catch (Throwable throwable) {
            if (builtBuffer2 != null) {
                try {
                    builtBuffer2.close();
                } catch (Throwable throwable2) {
                    throwable.addSuppressed(throwable2);
                }
            }

            throw throwable;
        }

        if (builtBuffer != null) {
            builtBuffer.close();
        }
    }

    public static final class RenderStateGuard implements AutoCloseable {
        private final GlStateSnapshot glState = GlStateSnapshot.capture();
        private final boolean openGl = GlStateSnapshot.isOpenGl();
        private final int[] scissorBox = new int[4];
        private final boolean scissorEnabled;

        RenderStateGuard() {
            if (!this.openGl) {
                this.scissorEnabled = false;
            } else {
                GL11.glGetIntegerv(3088, this.scissorBox);
                this.scissorEnabled = GL11.glIsEnabled(3089);
            }
        }

        @Override
        public void close() {
            this.glState.restore();
            if (this.openGl) {
                GlStateManager._scissorBox(this.scissorBox[0], this.scissorBox[1], this.scissorBox[2], this.scissorBox[3]);
                if (this.scissorEnabled) {
                    GlStateManager._enableScissorTest();
                } else {
                    GlStateManager._disableScissorTest();
                }
            }
        }
    }
}
