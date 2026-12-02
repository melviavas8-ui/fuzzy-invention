package klodovka.daamky.client.util.player;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.IMinecraft;

public final class FallUtil implements IMinecraft {
    public static double predictFallDistance(double d) {
        if (mc.player == null) {
            return 0.0;
        }

        double d2 = d;
        double d3 = mc.player.getDeltaMovement().y;
        double d4 = mc.player.fallDistance;

        for (int i = 0; d2 > 0.0 && i < 200; i++) {
            d3 = (d3 - 0.08) * 0.98;
            if (d3 < 0.0) {
                d4 += Math.min(-d3, d2);
            }

            d2 += d3;
        }

        return d4;
    }

    public static double getFallDistanceToGround() {
        return predictFallDistance(getDistanceToGround(mc.player));
    }

    public static double predictFallDistanceAfterTicks(int i) {
        if (mc.player == null) {
            return 0.0;
        }

        double d = mc.player.getDeltaMovement().y;
        double d2 = mc.player.fallDistance;

        for (int i2 = 0; i2 < i; i2++) {
            d = (d - 0.08) * 0.98;
            if (d < 0.0) {
                d2 += -d;
            }
        }

        return d2;
    }

    public static int getTicksToFall(double d) {
        return getTicksToFall(mc.player, d);
    }

    public static int getTicksToFall(LivingEntity livingEntity, double d) {
        if (livingEntity != null && !(d <= 1.0E-4)) {
            double d2 = d;
            double d3 = livingEntity.getDeltaMovement().y;

            int i;
            for (i = 0; d2 > 0.0 && i < 200; i++) {
                d3 = (d3 - 0.08) * 0.98;
                d2 -= -d3;
            }

            return i;
        } else {
            return 0;
        }
    }

    public static int getTicksToGround() {
        return getTicksToGround(mc.player);
    }

    public static int getTicksToGround(LivingEntity livingEntity) {
        return livingEntity == null ? 0 : getTicksToFall(livingEntity, getDistanceToGround(livingEntity));
    }

    public static double getDistanceToGround(LivingEntity livingEntity) {
        if (mc.level != null && livingEntity != null) {
            AABB box = livingEntity.getBoundingBox();
            double d = box.minY;
            int i = Mth.floor(box.minX);
            int i2 = Mth.floor(box.maxX);
            int i3 = Mth.floor(box.minZ);
            int i4 = Mth.floor(box.maxZ);
            int i5 = Mth.floor(d);
            double d2 = Double.NEGATIVE_INFINITY;

            for (int i6 = i5; i6 >= Math.max(mc.level.getMinY(), i5 - 256); i6--) {
                for (int i7 = i; i7 <= i2; i7++) {
                    for (int i8 = i3; i8 <= i4; i8++) {
                        BlockPos blockPos = new BlockPos(i7, i6, i8);
                        BlockState blockState = mc.level.getBlockState(blockPos);
                        VoxelShape voxelShape = blockState.getCollisionShape(mc.level, blockPos);
                        if (!voxelShape.isEmpty()) {
                            for (AABB box2 : voxelShape.toAabbs()) {
                                double d3 = blockPos.getY() + box2.maxY;
                                if (d3 <= d + 0.001 && d3 > d2) {
                                    d2 = d3;
                                }
                            }
                        }

                        FluidState fluidState = mc.level.getFluidState(blockPos);
                        if (!fluidState.isEmpty()) {
                            VoxelShape voxelShape2 = fluidState.getShape(mc.level, blockPos);
                            if (!voxelShape2.isEmpty()) {
                                for (AABB box3 : voxelShape2.toAabbs()) {
                                    double d4 = blockPos.getY() + box3.maxY;
                                    if (d4 <= d + 0.001 && d4 > d2) {
                                        d2 = d4;
                                    }
                                }
                            }
                        }
                    }
                }

                if (d2 != Double.NEGATIVE_INFINITY) {
                    return Math.max(0.0, d - d2);
                }
            }

            double d5 = raycastDistanceDown(livingEntity, livingEntity.getX(), d, livingEntity.getZ());
            double d6 = Math.min(d5, raycastDistanceDown(livingEntity, box.minX + 0.001, d, box.minZ + 0.001));
            double d7 = Math.min(d6, raycastDistanceDown(livingEntity, box.minX + 0.001, d, box.maxZ - 0.001));
            double d8 = Math.min(d7, raycastDistanceDown(livingEntity, box.maxX - 0.001, d, box.minZ + 0.001));
            return Math.min(d8, raycastDistanceDown(livingEntity, box.maxX - 0.001, d, box.maxZ - 0.001));
        } else {
            return 0.0;
        }
    }

    private static double raycastDistanceDown(LivingEntity livingEntity, double d, double d2, double d3) {
        Vec3 vec3d = new Vec3(d, d2, d3);
        BlockHitResult blockHitResult = mc.level.clip(new ClipContext(vec3d, vec3d.add(0.0, -256.0, 0.0), Block.COLLIDER, Fluid.ANY, livingEntity));
        return blockHitResult.getType() == Type.MISS ? 256.0 : vec3d.y - blockHitResult.getLocation().y;
    }

    public static boolean isInLiquid() {
        return mc.player != null && (mc.player.isInWater() || mc.player.isInLava());
    }

    public static boolean isFallDamageExempt() {
        return mc.player == null
            ? true
            : isInLiquid()
                || mc.player.onClimbable()
                || mc.player.isFallFlying()
                || mc.player.isPassenger()
                || mc.player.getAbilities().flying
                || mc.player.isInPowderSnow
                || mc.player.hasEffect(MobEffects.SLOW_FALLING)
                || mc.player.hasEffect(MobEffects.LEVITATION)
                || ServerManager.isInCobweb()
                || ServerManager.isInBerryBush();
    }

    private FallUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
