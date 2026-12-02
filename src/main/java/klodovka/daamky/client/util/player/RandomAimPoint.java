package klodovka.daamky.client.util.player;

import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class RandomAimPoint {
    private Vec3 currentPoint = null;
    private Vec3 targetPoint = null;
    private Entity lastEntity;
    private float progress = 1.0F;
    private float speed;

    public RandomAimPoint(float f) {
        this.speed = f;
    }

    public Vec3 getPoint(Entity entity, float f, boolean flag) {
        if (entity != this.lastEntity) {
            flag = true;
        }

        this.lastEntity = entity;
        List list = AimPointUtil.getBandPoints(entity, f);
        if (list.isEmpty()) {
            return new Vec3(entity.getX(), entity.getY(), entity.getZ());
        }

        if (this.currentPoint == null) {
            this.currentPoint = (Vec3)list.get(new Random().nextInt(list.size()));
            this.targetPoint = this.currentPoint;
        }

        if (flag && this.progress >= 1.0F) {
            this.targetPoint = (Vec3)list.get(new Random().nextInt(list.size()));
            this.progress = 0.0F;
        }

        if (this.progress < 1.0F) {
            this.progress = this.progress + this.speed;
            if (this.progress > 1.0F) {
                this.progress = 1.0F;
            }

            this.currentPoint = new Vec3(
                AimPointUtil.lerp(this.currentPoint.x, this.targetPoint.x, this.progress),
                AimPointUtil.lerp(this.currentPoint.y, this.targetPoint.y, this.progress),
                AimPointUtil.lerp(this.currentPoint.z, this.targetPoint.z, this.progress)
            );
        }

        return new Vec3(
            Mth.clamp(this.currentPoint.x, entity.getBoundingBox().minX, entity.getBoundingBox().maxX),
            Mth.clamp(this.currentPoint.y, entity.getBoundingBox().minY, entity.getBoundingBox().maxY),
            Mth.clamp(this.currentPoint.z, entity.getBoundingBox().minZ, entity.getBoundingBox().maxZ)
        );
    }

    public float getSpeed() {
        return this.speed;
    }

    public void setSpeed(float f) {
        this.speed = f;
    }
}
