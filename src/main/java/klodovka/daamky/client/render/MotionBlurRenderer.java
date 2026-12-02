package klodovka.daamky.client.render;

import com.mojang.renderpearl.api.GpuFormat;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import klodovka.daamky.client.feature.impl.render.MotionBlur;
import klodovka.daamky.client.render.shader.AmbienceRenderer;
import klodovka.daamky.client.render.shader.BlurRectUniformStorage;
import klodovka.daamky.client.render.shader.BlurRectUniforms;
import klodovka.daamky.client.render.shader.FullscreenPass;
import klodovka.daamky.client.render.shader.GlStateSnapshot;
import klodovka.daamky.client.render.shader.MotionBlurUniformStorage;
import klodovka.daamky.client.render.shader.MotionBlurUniforms;
import klodovka.daamky.client.render.shader.Pipelines;

public enum MotionBlurRenderer {
    INSTANCE;

    private static final boolean ZERO_TO_ONE_DEPTH;
    private final Matrix4f projection = new Matrix4f();
    private final Vector3f velocity = new Vector3f();
    private TextureTarget captureTarget;
    private long lastTime;
    private ClientLevel lastWorld;
    private Vec3 lastPos;
    private float lastYaw;
    private float lastPitch;
    private float yawSpeed;
    private float pitchSpeed;

    public void setProjection(Matrix4f matrix4f) {
        this.projection.set(matrix4f);
    }

    public void render(GameRenderer gameRenderer) {
        Minecraft minecraftClient = Minecraft.getInstance();
        MotionBlur motionBlur = MotionBlur.getInstance();
        if (motionBlur != null && motionBlur.isEnabled() && minecraftClient.player != null && minecraftClient.level != null) {
            RenderTarget framebuffer = minecraftClient.gameRenderer.mainRenderTarget();
            if (AmbienceRenderer.isFramebufferUsable(framebuffer)) {
                Camera camera = gameRenderer.mainCamera();
                this.updateVelocity(camera, minecraftClient.level);
                float f = motionBlur.getStrength().getValue() / 60.0F;
                boolean flag = Math.abs(this.yawSpeed) + Math.abs(this.pitchSpeed) > 0.5F;
                if (this.velocity.length() > 0.5F || flag) {
                    GpuBufferSlice gpuBufferSlice = MotionBlurUniformStorage.write(this.buildUniforms(camera, f));
                    this.captureTarget = ensureTarget(this.captureTarget, framebuffer.width, framebuffer.height);
                    GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                    GpuSampler gpuSampler2 = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);

                    try (FullscreenPass.RenderStateGuard renderStateGuard = FullscreenPass.guardState()) {
                        GpuBufferSlice gpuBufferSlice2 = BlurRectUniformStorage.write(new BlurRectUniforms(0.0F, 0.0F, 1.0F, 1.0F, 0.0F));
                        FullscreenPass.blitWithUniforms(Pipelines.CLAMP_COPY, this.captureTarget, framebuffer.getColorTextureView(), gpuSampler2, gpuBufferSlice2);
                        FullscreenPass.drawMotionBlur(
                            Pipelines.MOTION_BLUR, framebuffer, this.captureTarget.getColorTextureView(), framebuffer.getDepthTextureView(), gpuSampler, gpuSampler2, gpuBufferSlice
                        );
                    }
                }
            }
        } else {
            this.reset();
        }
    }

    public void reset() {
        if (this.captureTarget != null) {
            this.captureTarget.destroyBuffers();
            this.captureTarget = null;
        }

        this.lastTime = 0L;
        this.lastWorld = null;
        this.lastPos = null;
        this.yawSpeed = 0.0F;
        this.pitchSpeed = 0.0F;
        this.velocity.zero();
    }

    private void updateVelocity(Camera camera, ClientLevel clientWorld) {
        long l = System.nanoTime();
        float f = this.lastTime == 0L ? 0.0F : (float)(l - this.lastTime) / 1.0E9F;
        this.lastTime = l;
        Vec3 vec3d = camera.position();
        float f2 = camera.yRot();
        float f3 = camera.xRot();
        boolean flag = this.lastPos != null && clientWorld == this.lastWorld && f > 0.0F && f < 0.2F && vec3d.distanceToSqr(this.lastPos) < 100.0;
        if (flag) {
            float f4 = 1.0F - (float)Math.exp(-f / 0.05F);
            this.yawSpeed = Mth.lerp(f4, this.yawSpeed, Mth.wrapDegrees(f2 - this.lastYaw) / f);
            this.pitchSpeed = Mth.lerp(f4, this.pitchSpeed, (f3 - this.lastPitch) / f);
            Vector3f vector3f = new Vector3f((float)(vec3d.x - this.lastPos.x), (float)(vec3d.y - this.lastPos.y), (float)(vec3d.z - this.lastPos.z)).div(f);
            this.velocity.lerp(vector3f, f4);
        } else {
            this.yawSpeed = 0.0F;
            this.pitchSpeed = 0.0F;
            this.velocity.zero();
        }

        this.lastWorld = clientWorld;
        this.lastPos = vec3d;
        this.lastYaw = f2;
        this.lastPitch = f3;
    }

    private MotionBlurUniforms buildUniforms(Camera camera, float f) {
        Matrix4f matrix4f;
        Matrix4f matrix4f2;
        Vector3f vector3f;
        Vector3f vector3f2;
        Entity entity;
        boolean flag;
        label31: {
            float f2 = camera.yRot() - this.yawSpeed * f;
            float f3 = Mth.clamp(camera.xRot() - this.pitchSpeed * f, -90.0F, 90.0F);
            matrix4f = viewRotation(camera.yRot(), camera.xRot()).invert();
            Vector3f vector3f3 = new Vector3f(this.velocity).mul(f * 0.02F);
            matrix4f2 = viewRotation(f2, f3).translate(vector3f3).mul(matrix4f);
            vector3f = new Vector3f(Float.MAX_VALUE);
            vector3f2 = new Vector3f(-Float.MAX_VALUE);
            entity = camera.entity();
            boolean flag2;
            if (entity != null) {
                if (!camera.isDetached()) {
                    flag = entity.isPassenger();
                    break label31;
                }

                flag2 = true;
            } else {
                flag2 = false;
            }

            flag = flag2;
        }

        if (flag) {
            Vec3 vec3d = camera.position();
            float f4 = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);

            for (Entity entity2 : new Entity[]{entity, entity.getRootVehicle()}) {
                Vec3 vec3d2 = entity2.getPosition(f4).subtract(vec3d);
                float f5 = entity2.getBbWidth() * 0.5F + 0.4F;
                vector3f.min(new Vector3f((float)vec3d2.x - f5, (float)vec3d2.y - 0.2F, (float)vec3d2.z - f5));
                vector3f2.max(new Vector3f((float)vec3d2.x + f5, (float)vec3d2.y + entity2.getBbHeight() + 0.4F, (float)vec3d2.z + f5));
            }
        }

        return new MotionBlurUniforms(
            this.projection,
            new Matrix4f(this.projection).invert(),
            matrix4f2,
            matrix4f,
            vector3f,
            vector3f2,
            flag,
            GlStateSnapshot.isOpenGl() ? 0.0F : 1.0F,
            0.25F,
            ZERO_TO_ONE_DEPTH
        );
    }

    private static Matrix4f viewRotation(float f, float f2) {
        Quaternionf quaternionf = new Quaternionf().rotationYXZ((float) Math.PI - f * (float) (Math.PI / 180.0), -f2 * (float) (Math.PI / 180.0), 0.0F);
        return new Matrix4f().rotation(quaternionf.conjugate());
    }

    private static TextureTarget ensureTarget(TextureTarget simpleFramebuffer, int i, int i2) {
        int i3 = Math.max(1, i);
        int i4 = Math.max(1, i2);
        if (simpleFramebuffer == null) {
            return new TextureTarget("daamky_motion_blur_capture", i3, i4, GpuFormat.RGBA8_UNORM, null);
        }

        if (simpleFramebuffer.width != i3 || simpleFramebuffer.height != i4) {
            simpleFramebuffer.resize(i3, i4);
        }

        return simpleFramebuffer;
    }

    static {
        if (new Matrix4f().perspective(1.0F, 1.0F, 1.0F, 2.0F).m22() > -2.5F) {
            ZERO_TO_ONE_DEPTH = true;
        } else {
            ZERO_TO_ONE_DEPTH = false;
        }
    }
}
