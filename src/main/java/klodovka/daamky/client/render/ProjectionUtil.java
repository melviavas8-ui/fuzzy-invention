package klodovka.daamky.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ProjectionUtil {
    private static final Minecraft MC = Minecraft.getInstance();
    private static Matrix4f modelViewMatrix;
    private static Matrix4f projectionMatrix;
    private static Frustum frustum;

    public static void updateMatrices(Matrix4f matrix4f, Matrix4f matrix4f2) {
        modelViewMatrix = new Matrix4f(matrix4f);
        projectionMatrix = new Matrix4f(matrix4f2);
        Frustum frustum2 = new Frustum(new Matrix4f(matrix4f), new Matrix4f(matrix4f2));
        Vec3 vec3d = MC.gameRenderer.mainCamera().position();
        frustum2.prepare(vec3d.x, vec3d.y, vec3d.z);
        frustum = frustum2;
    }

    public static boolean isVisible(AABB box) {
        return frustum == null || frustum.isVisible(box);
    }

    public static boolean isVisible(double d, double d2, double d3) {
        return frustum == null || frustum.pointInFrustum(d, d2, d3);
    }

    public static Vec3 getPointInFront(double d) {
        Camera camera = MC.gameRenderer.mainCamera();
        Vec3 vec3d = camera.position();
        if (modelViewMatrix != null && projectionMatrix != null) {
            Matrix4f matrix4f = new Matrix4f(projectionMatrix).mul(modelViewMatrix).invert();
            Vector3f vector3f = matrix4f.transformProject(new Vector3f(0.0F, 0.0F, -1.0F));
            Vector3f vector3f2 = matrix4f.transformProject(new Vector3f(0.0F, 0.0F, 0.5F));
            Vector3f vector3f3;
            Vector3f vector3f4;
            if (vector3f.lengthSquared() <= vector3f2.lengthSquared()) {
                vector3f3 = vector3f;
                vector3f4 = vector3f2;
            } else {
                vector3f3 = vector3f2;
                vector3f4 = vector3f;
            }

            Vector3f vector3f5 = vector3f4.sub(vector3f3).normalize();
            return vec3d.add(vector3f3.x + vector3f5.x * d, vector3f3.y + vector3f5.y * d, vector3f3.z + vector3f5.z * d);
        } else {
            return vec3d.add(Vec3.directionFromRotation(camera.xRot(), camera.yRot()).scale(d));
        }
    }

    public static Vector2f worldToScreen(Vec3 vec3d) {
        return worldToScreen(vec3d.x, vec3d.y, vec3d.z);
    }

    public static Vector2f worldToScreen(double d, double d2, double d3) {
        if (modelViewMatrix != null && projectionMatrix != null) {
            Camera camera = MC.gameRenderer.mainCamera();
            Vec3 vec3d = camera.position();
            float f = (float)(d - vec3d.x);
            float f2 = (float)(d2 - vec3d.y);
            float f3 = (float)(d3 - vec3d.z);
            Vector4f vector4f = new Vector4f(f, f2, f3, 1.0F);
            vector4f.mul(modelViewMatrix).mul(projectionMatrix);
            if (vector4f.w <= 0.0F) {
                return null;
            }

            Vector4f vector4f2 = vector4f.div(vector4f.w);
            float f4 = (vector4f2.x + 1.0F) / 2.0F * GuiScale.getScaledWidthInt();
            float f5 = (1.0F - vector4f2.y) / 2.0F * GuiScale.getScaledHeightInt();
            return new Vector2f(f4, f5);
        } else {
            return null;
        }
    }

    public static float getPixelsPerBlock(double d) {
        return projectionMatrix == null ? 0.0F : (float)(projectionMatrix.m11() * MC.getWindow().getHeight() / (2.0 * Math.max(d, 0.5)));
    }

    public static float getScaledSize(float f, double d) {
        return Mth.clamp(f * getPixelsPerBlock(d), 1.0F, 36.0F);
    }

    public static Vec3 getInterpolatedPos(Entity entity, float f) {
        return new Vec3(
            Mth.lerp(f, entity.xOld, entity.getX()),
            Mth.lerp(f, entity.yOld, entity.getY()),
            Mth.lerp(f, entity.zOld, entity.getZ())
        );
    }

    private ProjectionUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
