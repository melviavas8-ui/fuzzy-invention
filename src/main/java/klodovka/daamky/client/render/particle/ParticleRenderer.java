package klodovka.daamky.client.render.particle;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import klodovka.daamky.client.render.MeshDrawUtil;
import klodovka.daamky.client.render.ProjectionUtil;
import klodovka.daamky.client.render.shader.Pipelines;
import klodovka.daamky.client.render.texture.Texture;
import klodovka.daamky.client.util.color.ColorUtil;

public final class ParticleRenderer {
    private static final int MAX_PARTICLES = 4096;
    private static final int BYTES_PER_PARTICLE = 96;
    private final List<WorldParticle> particles = new ArrayList<>();
    private final Map<Texture, List<WorldParticle>> particlesByTexture = new EnumMap<>(Texture.class);
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f corner1 = new Vector3f();
    private final Vector3f corner2 = new Vector3f();
    private final Vector3f corner3 = new Vector3f();
    private final Vector3f corner4 = new Vector3f();
    private float trailLength;
    private boolean trailOnly;
    public static final int TRAIL_SEGMENTS = 8;

    public static float getTrailFade(int i) {
        float f = 1.0F - i / 9.0F;
        return f * f * 0.75F;
    }

    public void addParticle(WorldParticle worldParticle) {
        if (this.particles.size() >= 4096) {
            this.particles.remove(0);
        }

        this.particles.add(worldParticle);
    }

    public void tick() {
        if (!this.particles.isEmpty()) {
            this.particles.removeIf(WorldParticle::isExpired);

            for (WorldParticle worldParticle : this.particles) {
                worldParticle.tick(this.particles);
            }
        }
    }

    public void clear() {
        this.particles.clear();
    }

    public boolean isEmpty() {
        return this.particles.isEmpty();
    }

    public void render(PoseStack matrixStack, Camera camera, float f, boolean flag) {
        this.renderInternal(matrixStack, camera, f, flag, 0.0F, false);
    }

    public void renderTrails(PoseStack matrixStack, Camera camera, float f, boolean flag, float f2) {
        if (f2 > 0.0F) {
            this.renderInternal(matrixStack, camera, f, flag, f2, true);
        }
    }

    private void renderInternal(PoseStack matrixStack, Camera camera, float f, boolean flag, float f2, boolean flag2) {
        if (!this.particles.isEmpty()) {
            this.trailLength = f2;
            this.trailOnly = flag2;
            Iterator iterator2 = this.particlesByTexture.values().iterator();

            while (iterator2.hasNext()) {
                ((List)iterator2.next()).clear();
            }

            for (WorldParticle worldParticle : this.particles) {
                double radius = Math.max(0.05, worldParticle.getSize());
                double x = worldParticle.getLerpedX(f), y = worldParticle.getLerpedY(f), z = worldParticle.getLerpedZ(f);
                if (ProjectionUtil.isVisible(new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius))) {
                    this.particlesByTexture.computeIfAbsent(worldParticle.getTexture(), texture2 -> new ArrayList<>()).add(worldParticle);
                }
            }

            Vec3 vec3d = camera.position();
            Quaternionf quaternionf = camera.rotation();
            Matrix4f matrix4f = matrixStack.last().pose();
            RenderPipeline renderPipeline = flag ? Pipelines.PARTICLE_BLOOM : Pipelines.PARTICLE_TEXTURE;

            for (Entry entry : this.particlesByTexture.entrySet()) {
                List list = (List)entry.getValue();
                if (!list.isEmpty()) {
                    if (!flag) {
                        ((List<WorldParticle>)list).sort(Comparator.comparingDouble((WorldParticle particle) ->
                            vec3d.distanceToSqr(particle.getLerpedX(f), particle.getLerpedY(f), particle.getLerpedZ(f))).reversed());
                    }
                    this.renderBatch((Texture)entry.getKey(), list, matrix4f, quaternionf, vec3d, f, renderPipeline);
                }
            }
        }
    }

    public void renderSingle(
        PoseStack matrixStack, Camera camera, Texture texture, double d, double d2, double d3, float f, float f2, int i, boolean flag
    ) {
        if (ProjectionUtil.isVisible(d, d2, d3)) {
            Vec3 vec3d = camera.position();

            try (ByteBufferBuilder bufferAllocator = new ByteBufferBuilder(352)) {
                BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                this.putQuad(
                    bufferBuilder,
                    matrixStack.last().pose(),
                    camera.rotation(),
                    (float)(d - vec3d.x),
                    (float)(d2 - vec3d.y),
                    (float)(d3 - vec3d.z),
                    f,
                    f2,
                    i
                );
                MeshData builtBuffer = bufferBuilder.build();
                if (builtBuffer != null) {
                    RenderPipeline renderPipeline = flag ? Pipelines.PARTICLE_BLOOM : Pipelines.PARTICLE_TEXTURE;
                    MeshDrawUtil.drawLabeledTextured(renderPipeline, builtBuffer, "daamky particles", texture.getIdentifier());
                }
            }
        }
    }

    private void renderBatch(Texture texture, List<WorldParticle> worldParticles, Matrix4f matrix4f, Quaternionf quaternionf, Vec3 vec3d, float f, RenderPipeline renderPipeline) {
        int i = this.getTrailSegmentCount();
        int i2 = this.trailOnly ? 1 : 0;

        try (ByteBufferBuilder bufferAllocator = new ByteBufferBuilder(worldParticles.size() * (i + 1) * 96 + 256)) {
            BufferBuilder bufferBuilder = new BufferBuilder(bufferAllocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (WorldParticle worldParticle : worldParticles) {
                int i3 = worldParticle.getFadedColor(worldParticle.getProgress(f));
                if (ColorUtil.alpha(i3) > 1) {
                    float f2 = worldParticle.getSize();
                    if (worldParticle.shouldShrinkWithFade()) {
                        f2 *= ColorUtil.alphaf(i3);
                    }

                    if (!(f2 <= 0.001F)) {
                        for (int i4 = i; i4 >= i2; i4--) {
                            float f3 = i4 == 0 ? 1.0F : getTrailFade(i4);
                            int i5 = ColorUtil.multiplyAlpha(i3, f3);
                            if (ColorUtil.alpha(i5) > 1) {
                                float f4 = f - this.trailLength * i4 / 8.0F;
                                float f5 = f2 * (0.45F + 0.55F * f3);
                                float f6 = (float)(worldParticle.getLerpedX(f4) - vec3d.x);
                                float f7 = (float)(worldParticle.getLerpedY(f4) + f5 / 5.0F - vec3d.y);
                                float f8 = (float)(worldParticle.getLerpedZ(f4) - vec3d.z);
                                this.putQuad(bufferBuilder, matrix4f, quaternionf, f6, f7, f8, f5, worldParticle.getLerpedRotation(f4), i5);
                            }
                        }
                    }
                }
            }

            MeshData builtBuffer = bufferBuilder.build();
            if (builtBuffer != null) {
                MeshDrawUtil.drawLabeledTextured(renderPipeline, builtBuffer, "daamky particles", texture.getIdentifier());
            }
        }
    }

    private int getTrailSegmentCount() {
        return this.trailLength > 0.0F ? 8 : 0;
    }

    private void putQuad(BufferBuilder bufferBuilder, Matrix4f matrix4f, Quaternionf quaternionf, float f, float f2, float f3, float f4, float f5, int i) {
        this.rotation.set(quaternionf).rotateZ((float)Math.toRadians(f5));
        float f6 = f4 / 2.0F;
        this.corner1.set(-f6, -f6, 0.0F).rotate(this.rotation).add(f, f2, f3);
        this.corner2.set(-f6, f6, 0.0F).rotate(this.rotation).add(f, f2, f3);
        this.corner3.set(f6, f6, 0.0F).rotate(this.rotation).add(f, f2, f3);
        this.corner4.set(f6, -f6, 0.0F).rotate(this.rotation).add(f, f2, f3);
        bufferBuilder.addVertex(matrix4f, this.corner1.x, this.corner1.y, this.corner1.z).setUv(0.0F, 1.0F).setColor(i);
        bufferBuilder.addVertex(matrix4f, this.corner2.x, this.corner2.y, this.corner2.z).setUv(0.0F, 0.0F).setColor(i);
        bufferBuilder.addVertex(matrix4f, this.corner3.x, this.corner3.y, this.corner3.z).setUv(1.0F, 0.0F).setColor(i);
        bufferBuilder.addVertex(matrix4f, this.corner4.x, this.corner4.y, this.corner4.z).setUv(1.0F, 1.0F).setColor(i);
    }
}
