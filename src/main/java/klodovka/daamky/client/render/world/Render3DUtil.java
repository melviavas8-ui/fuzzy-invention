package klodovka.daamky.client.render.world;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import klodovka.daamky.client.render.MeshDrawUtil;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.util.color.ColorUtil;

public final class Render3DUtil {
    private static final ByteBufferBuilder BUFFER = new ByteBufferBuilder(2048) {
        @Override
        public void close() {
            this.discard();
        }
    };
    public static final float LINE_WIDTH = 2.0F;

    public static void drawBox(PoseStack matrixStack, AABB box, int i, int i2) {
        drawFilledBox(matrixStack, box, i2);
        drawOutlinedBox(matrixStack, box, i);
    }

    public static void drawGlowBox(PoseStack matrixStack, AABB box, int i, int i2) {
        drawFilledBox(matrixStack, box, i2);
        drawGlowOutlinedBox(matrixStack, box, i);
    }

    public static void drawDepthBox(PoseStack matrixStack, AABB box, int i, int i2) {
        Vec3 vec3d = getCameraPos();
        float f = (float)(box.minX - vec3d.x);
        float f2 = (float)(box.minY - vec3d.y);
        float f3 = (float)(box.minZ - vec3d.z);
        float f4 = (float)(box.maxX - vec3d.x);
        float f5 = (float)(box.maxY - vec3d.y);
        float f6 = (float)(box.maxZ - vec3d.z);
        drawFilledWithPipeline(matrixStack, f, f2, f3, f4, f5, f6, i2, Pipelines.BOX_QUADS_DEPTH);
        drawOutlineWithPipeline(matrixStack, f, f2, f3, f4, f5, f6, i, 2.0F, Pipelines.AA_LINE_DEPTH);
    }

    public static void drawFilledBox(PoseStack matrixStack, AABB box, int i) {
        Vec3 vec3d = getCameraPos();
        drawFilled(
            matrixStack,
            (float)(box.minX - vec3d.x),
            (float)(box.minY - vec3d.y),
            (float)(box.minZ - vec3d.z),
            (float)(box.maxX - vec3d.x),
            (float)(box.maxY - vec3d.y),
            (float)(box.maxZ - vec3d.z),
            i
        );
    }

    public static void drawOutlinedBox(PoseStack matrixStack, AABB box, int i) {
        Vec3 vec3d = getCameraPos();
        drawOutline(
            matrixStack,
            (float)(box.minX - vec3d.x),
            (float)(box.minY - vec3d.y),
            (float)(box.minZ - vec3d.z),
            (float)(box.maxX - vec3d.x),
            (float)(box.maxY - vec3d.y),
            (float)(box.maxZ - vec3d.z),
            i
        );
    }

    public static void drawGlowOutlinedBox(PoseStack matrixStack, AABB box, int i) {
        Vec3 vec3d = getCameraPos();
        drawOutlineWithPipeline(
            matrixStack,
            (float)(box.minX - vec3d.x),
            (float)(box.minY - vec3d.y),
            (float)(box.minZ - vec3d.z),
            (float)(box.maxX - vec3d.x),
            (float)(box.maxY - vec3d.y),
            (float)(box.maxZ - vec3d.z),
            i,
            2.0F,
            Pipelines.AA_LINE_GLOW
        );
    }

    public static void drawBox(
        PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i, int i2, boolean flag, boolean flag2
    ) {
        if (flag2) {
            drawFilled(matrixStack, f, f2, f3, f4, f5, f6, i2);
        }

        if (flag) {
            drawOutline(matrixStack, f, f2, f3, f4, f5, f6, i);
        }
    }

    public static void drawOutline(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i) {
        drawOutline(matrixStack, f, f2, f3, f4, f5, f6, i, 2.0F);
    }

    public static void drawOutline(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i, float f7) {
        drawOutlineWithPipeline(matrixStack, f, f2, f3, f4, f5, f6, i, f7, Pipelines.LINES_NO_DEPTH);
    }

    private static void drawOutlineWithPipeline(
        PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i, float f7, RenderPipeline renderPipeline
    ) {
        try (ByteBufferBuilder bufferAllocator = BUFFER) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            emitOutline(bufferBuilder, matrixStack.last(), f, f2, f3, f4, f5, f6, i, f7);
            MeshData builtBuffer = bufferBuilder.build();
            if (builtBuffer != null) {
                drawMesh(renderPipeline, builtBuffer);
            }
        }
    }

    public static void drawLines(PoseStack matrixStack, List<Vec3> vec3ds, int i, float f) {
        drawLinesInternal(matrixStack, vec3ds, i, f, Pipelines.AA_LINE);
    }

    public static void drawGlowLines(PoseStack matrixStack, List<Vec3> vec3ds, int i, float f) {
        drawLinesInternal(matrixStack, vec3ds, i, f, Pipelines.AA_LINE_GLOW);
    }

    public static void drawLines(PoseStack matrixStack, List<Vec3> vec3ds, int i, float f, RenderPipeline renderPipeline) {
        if (vec3ds.size() >= 2) {
            try (ByteBufferBuilder bufferAllocator = new ByteBufferBuilder(vec3ds.size() * 64 + 256)) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
                emitLines(bufferBuilder, matrixStack.last(), vec3ds, i, f);
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer != null) {
                    drawMesh(renderPipeline, builtBuffer);
                }
            }
        }
    }

    public static void drawGradientLines(PoseStack matrixStack, List<Vec3> vec3ds, int[] ints, float[] floats, RenderPipeline renderPipeline) {
        int i = Math.min(vec3ds.size(), Math.min(ints.length, floats.length));
        if (i >= 2) {
            Vec3 vec3d = getCameraPos();

            try (ByteBufferBuilder bufferAllocator = new ByteBufferBuilder(i * 64 + 256)) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
                Pose entry = matrixStack.last();

                for (int i2 = 0; i2 < i - 1; i2++) {
                    Vec3 vec3d2 = (Vec3)vec3ds.get(i2);
                    Vec3 vec3d3 = (Vec3)vec3ds.get(i2 + 1);
                    if (!(vec3d2.distanceToSqr(vec3d3) < 1.0E-8)) {
                        emitGradientLine(
                            bufferBuilder,
                            entry,
                            (float)(vec3d2.x - vec3d.x),
                            (float)(vec3d2.y - vec3d.y),
                            (float)(vec3d2.z - vec3d.z),
                            (float)(vec3d3.x - vec3d.x),
                            (float)(vec3d3.y - vec3d.y),
                            (float)(vec3d3.z - vec3d.z),
                            ints[i2],
                            ints[i2 + 1],
                            floats[i2],
                            floats[i2 + 1]
                        );
                    }
                }

                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer != null) {
                    drawMesh(renderPipeline, builtBuffer);
                }
            }
        }
    }

    public static void emitLines(BufferBuilder bufferBuilder, Pose entry, List<Vec3> vec3ds, int i, float f) {
        int i2 = vec3ds.size();
        if (i2 >= 2) {
            Vec3 vec3d = getCameraPos();

            for (int i3 = 0; i3 < i2; i3++) {
                Vec3 vec3d2 = (Vec3)vec3ds.get(i3);
                Vec3 vec3d3 = (Vec3)vec3ds.get((i3 + 1) % i2);
                if (!(vec3d2.distanceToSqr(vec3d3) < 1.0E-8)) {
                    emitLine(
                        bufferBuilder,
                        entry,
                        (float)(vec3d2.x - vec3d.x),
                        (float)(vec3d2.y - vec3d.y),
                        (float)(vec3d2.z - vec3d.z),
                        (float)(vec3d3.x - vec3d.x),
                        (float)(vec3d3.y - vec3d.y),
                        (float)(vec3d3.z - vec3d.z),
                        i,
                        f
                    );
                }
            }
        }
    }

    private static void drawLinesInternal(PoseStack matrixStack, List<Vec3> vec3ds, int i, float f, RenderPipeline renderPipeline) {
        int i2 = vec3ds.size();
        if (i2 >= 2) {
            Vec3 vec3d = getCameraPos();

            try (ByteBufferBuilder bufferAllocator = BUFFER) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
                Pose entry = matrixStack.last();
                int i3 = Math.max(1, i2 - 1);

                for (int i4 = 0; i4 < i2 - 1; i4++) {
                    Vec3 vec3d2 = (Vec3)vec3ds.get(i4);
                    Vec3 vec3d3 = (Vec3)vec3ds.get(i4 + 1);
                    if (!(vec3d2.distanceToSqr(vec3d3) < 1.0E-8)) {
                        int i5 = ColorUtil.multiplyAlpha(i, fadeFactor((float)i4 / i3));
                        int i6 = ColorUtil.multiplyAlpha(i, fadeFactor((float)(i4 + 1) / i3));
                        emitGradientLine(
                            bufferBuilder,
                            entry,
                            (float)(vec3d2.x - vec3d.x),
                            (float)(vec3d2.y - vec3d.y),
                            (float)(vec3d2.z - vec3d.z),
                            (float)(vec3d3.x - vec3d.x),
                            (float)(vec3d3.y - vec3d.y),
                            (float)(vec3d3.z - vec3d.z),
                            i5,
                            i6,
                            f,
                            f
                        );
                    }
                }

                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer != null) {
                    drawMesh(renderPipeline, builtBuffer);
                }
            }
        }
    }

    public static void drawFilled(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i) {
        drawFilledWithPipeline(matrixStack, f, f2, f3, f4, f5, f6, i, Pipelines.BOX_QUADS);
    }

    private static void drawFilledWithPipeline(
        PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i, RenderPipeline renderPipeline
    ) {
        try (ByteBufferBuilder bufferAllocator = BUFFER) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            emitFilled(bufferBuilder, matrixStack.last().pose(), f, f2, f3, f4, f5, f6, i);
            MeshData builtBuffer = bufferBuilder.build();
            if (builtBuffer != null) {
                drawMesh(renderPipeline, builtBuffer);
            }
        }
    }

    public static void emitOutline(BufferBuilder bufferBuilder, Pose entry, float f, float f2, float f3, float f4, float f5, float f6, int i, float f7) {
        emitLine(bufferBuilder, entry, f, f2, f3, f4, f2, f3, i, f7);
        emitLine(bufferBuilder, entry, f4, f2, f3, f4, f2, f6, i, f7);
        emitLine(bufferBuilder, entry, f4, f2, f6, f, f2, f6, i, f7);
        emitLine(bufferBuilder, entry, f, f2, f6, f, f2, f3, i, f7);
        emitLine(bufferBuilder, entry, f, f5, f3, f4, f5, f3, i, f7);
        emitLine(bufferBuilder, entry, f4, f5, f3, f4, f5, f6, i, f7);
        emitLine(bufferBuilder, entry, f4, f5, f6, f, f5, f6, i, f7);
        emitLine(bufferBuilder, entry, f, f5, f6, f, f5, f3, i, f7);
        emitLine(bufferBuilder, entry, f, f2, f3, f, f5, f3, i, f7);
        emitLine(bufferBuilder, entry, f4, f2, f3, f4, f5, f3, i, f7);
        emitLine(bufferBuilder, entry, f4, f2, f6, f4, f5, f6, i, f7);
        emitLine(bufferBuilder, entry, f, f2, f6, f, f5, f6, i, f7);
    }

    public static void emitFilled(BufferBuilder bufferBuilder, Matrix4f matrix4f, float f, float f2, float f3, float f4, float f5, float f6, int i) {
        emitFilledQuads(bufferBuilder, matrix4f, f, f2, f3, f4, f5, f6, i);
    }

    public static Render3DUtil.BoxBatch boxBatch() {
        return new Render3DUtil.BoxBatch(Pipelines.LINES_NO_DEPTH);
    }

    public static Render3DUtil.BoxBatch glowBoxBatch() {
        return new Render3DUtil.BoxBatch(Pipelines.AA_LINE_GLOW);
    }

    public static Render3DUtil.LineBatch lineBatch() {
        return new Render3DUtil.LineBatch(Pipelines.AA_LINE);
    }

    public static Render3DUtil.LineBatch glowLineBatch() {
        return new Render3DUtil.LineBatch(Pipelines.AA_LINE_GLOW);
    }

    private static void emitLine(BufferBuilder bufferBuilder, Pose entry, float f, float f2, float f3, float f4, float f5, float f6, int i, float f7) {
        emitGradientLine(bufferBuilder, entry, f, f2, f3, f4, f5, f6, i, i, f7, f7);
    }

    static void emitGradientLine(
        BufferBuilder bufferBuilder, Pose entry, float f, float f2, float f3, float f4, float f5, float f6, int i, int i2, float f7, float f8
    ) {
        float f9 = f4 - f;
        float f10 = f5 - f2;
        float f11 = f6 - f3;
        float f12 = 1.0F / (float)Math.sqrt(f9 * f9 + f10 * f10 + f11 * f11);
        float f13 = f9 * f12;
        float f14 = f10 * f12;
        float f15 = f11 * f12;
        bufferBuilder.addVertex(entry, f, f2, f3).setColor(i).setNormal(entry, f13, f14, f15).setLineWidth(f7);
        bufferBuilder.addVertex(entry, f4, f5, f6).setColor(i2).setNormal(entry, f13, f14, f15).setLineWidth(f8);
    }

    private static float fadeFactor(float f) {
        return Math.min(f / 0.33F, 1.0F);
    }

    private static void emitFilledQuads(BufferBuilder bufferBuilder, Matrix4f matrix4f, float f, float f2, float f3, float f4, float f5, float f6, int i) {
        bufferBuilder.addVertex(matrix4f, f, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f2, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f2, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f2, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f3).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f5, f6).setColor(i);
        bufferBuilder.addVertex(matrix4f, f4, f2, f6).setColor(i);
    }

    static void drawMesh(RenderPipeline renderPipeline, MeshData builtBuffer) {
        MeshDrawUtil.drawLabeled(renderPipeline, builtBuffer, "daamky 3d box");
    }

    static Vec3 getCameraPos() {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        return camera.position();
    }

    public static final class BoxBatch implements AutoCloseable {
        private final RenderPipeline pipeline;
        private ByteBufferBuilder fillAllocator;
        private BufferBuilder fillBuilder;
        private ByteBufferBuilder lineAllocator;
        private BufferBuilder lineBuilder;

        BoxBatch(RenderPipeline renderPipeline) {
            this.pipeline = renderPipeline;
        }

        public void fill(PoseStack matrixStack, AABB box, int i) {
            this.fill(matrixStack, (float)box.minX, (float)box.minY, (float)box.minZ, (float)box.maxX, (float)box.maxY, (float)box.maxZ, i);
        }

        public void fill(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i) {
            if (this.fillBuilder == null) {
                this.fillAllocator = new ByteBufferBuilder(8192);
                this.fillBuilder = new BufferBuilder(this.fillAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            }

            Render3DUtil.emitFilled(this.fillBuilder, matrixStack.last().pose(), f, f2, f3, f4, f5, f6, i);
        }

        public void outline(PoseStack matrixStack, AABB box, int i) {
            this.outline(matrixStack, (float)box.minX, (float)box.minY, (float)box.minZ, (float)box.maxX, (float)box.maxY, (float)box.maxZ, i);
        }

        public void outline(PoseStack matrixStack, float f, float f2, float f3, float f4, float f5, float f6, int i) {
            if (this.lineBuilder == null) {
                this.lineAllocator = new ByteBufferBuilder(8192);
                this.lineBuilder = new BufferBuilder(this.lineAllocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            }

            Render3DUtil.emitOutline(this.lineBuilder, matrixStack.last(), f, f2, f3, f4, f5, f6, i, 2.0F);
        }

        public void draw() {
            if (this.fillBuilder != null) {
                MeshData builtBuffer = this.fillBuilder.build();
                if (builtBuffer != null) {
                    Render3DUtil.drawMesh(Pipelines.BOX_QUADS, builtBuffer);
                }

                this.fillBuilder = null;
            }

            if (this.lineBuilder != null) {
                MeshData builtBuffer2 = this.lineBuilder.build();
                if (builtBuffer2 != null) {
                    Render3DUtil.drawMesh(this.pipeline, builtBuffer2);
                }

                this.lineBuilder = null;
            }
        }

        @Override
        public void close() {
            if (this.fillAllocator != null) {
                this.fillAllocator.close();
            }

            if (this.lineAllocator != null) {
                this.lineAllocator.close();
            }
        }
    }

    public static final class LineBatch implements AutoCloseable {
        private final RenderPipeline pipeline;
        private ByteBufferBuilder allocator;
        private BufferBuilder builder;

        LineBatch(RenderPipeline renderPipeline) {
            this.pipeline = renderPipeline;
        }

        public void line(PoseStack matrixStack, Vec3 vec3d, Vec3 vec3d2, int i, int i2, float f) {
            if (!(vec3d.distanceToSqr(vec3d2) < 1.0E-8)) {
                if (this.builder == null) {
                    if (this.allocator == null) {
                        this.allocator = new ByteBufferBuilder(8192);
                    }

                    this.builder = new BufferBuilder(this.allocator, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
                }

                Vec3 vec3d3 = Render3DUtil.getCameraPos();
                Render3DUtil.emitGradientLine(
                    this.builder,
                    matrixStack.last(),
                    (float)(vec3d.x - vec3d3.x),
                    (float)(vec3d.y - vec3d3.y),
                    (float)(vec3d.z - vec3d3.z),
                    (float)(vec3d2.x - vec3d3.x),
                    (float)(vec3d2.y - vec3d3.y),
                    (float)(vec3d2.z - vec3d3.z),
                    i,
                    i2,
                    f,
                    f
                );
            }
        }

        public void draw() {
            if (this.builder != null) {
                MeshData builtBuffer = this.builder.build();
                if (builtBuffer != null) {
                    Render3DUtil.drawMesh(this.pipeline, builtBuffer);
                }

                this.builder = null;
            }
        }

        @Override
        public void close() {
            if (this.allocator != null) {
                this.allocator.close();
            }
        }
    }
}
