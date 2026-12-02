package klodovka.daamky.client.util.player;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.math.Rotation;

public final class RaycastUtil implements IMinecraft {
    private RaycastUtil() {
    }

    public static Entity raycastEntity(Entity entity2, float f, float f2, double d) {
        Entity entity3 = mc.getCameraEntity();
        if (entity3 != null && mc.level != null && entity2 != null) {
            Vec3 vec3d = entity3.getEyePosition();
            Vec3 vec3d2 = getRotationVector(f2, f);
            Vec3 vec3d3 = vec3d.add(vec3d2.scale(d));
            AABB box = entity2.getBoundingBox().inflate(entity2.getPickRadius());
            EntityHitResult entityHitResult = raycastEntities(entity3, vec3d, vec3d3, box, entity4 -> !entity4.isSpectator() && entity4.isPickable(), d);
            return entityHitResult != null ? entityHitResult.getEntity() : null;
        } else {
            return null;
        }
    }

    public static boolean isLookingAt(LivingEntity livingEntity, float f, float f2, float f3, boolean flag) {
        return isLookingAtEntity(livingEntity, f, f2, f3, flag);
    }

    public static boolean isLookingAtEntity(Entity entity2, float f, float f2, float f3, boolean flag) {
        Entity entity3 = mc.getCameraEntity();
        if (entity3 != null && mc.level != null && entity2 != null) {
            double d = f3 * f3;
            Vec3 vec3d = entity3.getEyePosition();
            Vec3 vec3d2 = getDirection(f, f2).scale(f3);
            Vec3 vec3d3 = vec3d.add(vec3d2);
            AABB box = entity2.getBoundingBox();
            if (!flag) {
                HitResult hitResult = raycast(vec3d, vec3d3, Block.COLLIDER, Fluid.NONE);
                if (hitResult.getType() == Type.BLOCK) {
                    double d2 = vec3d.distanceToSqr(hitResult.getLocation());
                    if (d2 < d) {
                        d = d2;
                    }
                }
            }

            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(entity3, vec3d, vec3d3, box, entity4 -> !entity4.isSpectator() && entity4.isAlive() && entity4 == entity2, d);
            return entityHitResult != null;
        } else {
            return false;
        }
    }

    public static boolean isLookingAtBox(AABB box, float f, float f2, float f3) {
        Entity entity = mc.getCameraEntity();
        if (entity != null && mc.level != null && box != null) {
            Vec3 vec3d = entity.getEyePosition();
            Vec3 vec3d2 = getDirection(f, f2).scale(f3);
            Vec3 vec3d3 = vec3d.add(vec3d2);
            return box.clip(vec3d, vec3d3).isPresent();
        } else {
            return false;
        }
    }

    public static boolean isLookingAtFrom(Vec3 vec3d, LivingEntity livingEntity, float f, float f2, float f3, boolean flag) {
        if (mc.level != null && mc.player != null && vec3d != null && livingEntity != null) {
            double d = f3 * f3;
            Vec3 vec3d2 = getDirection(f, f2).scale(f3);
            Vec3 vec3d3 = vec3d.add(vec3d2);
            AABB box = livingEntity.getBoundingBox();
            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
                mc.player, vec3d, vec3d3, box, entity2 -> !entity2.isSpectator() && entity2.isAlive() && entity2 == livingEntity, d
            );
            return entityHitResult != null;
        } else {
            return false;
        }
    }

    public static EntityHitResult raycastEntities(Entity entity, Vec3 vec3d, Vec3 vec3d2, AABB box, Predicate<Entity> predicate, double d) {
        if (mc.level == null) {
            return null;
        }

        double d2 = d;
        Entity entity2 = null;
        Vec3 vec3d3 = null;

        for (Entity entity3 : mc.level.getEntities(entity, box, predicate)) {
            AABB box2 = entity3.getBoundingBox().inflate(entity3.getPickRadius());
            Optional<Vec3> optionalVec3d = box2.clip(vec3d, vec3d2);
            if (box2.contains(vec3d) || optionalVec3d.isPresent()) {
                double d3 = optionalVec3d.map(vec3d::distanceTo).orElse(0.0);
                if ((d3 < d2 || d2 == 0.0) && entity3.getRootVehicle() != entity.getRootVehicle()) {
                    entity2 = entity3;
                    vec3d3 = optionalVec3d.orElse(vec3d);
                    d2 = d3;
                }
            }
        }

        return entity2 == null ? null : new EntityHitResult(entity2, vec3d3);
    }

    public static HitResult raycastWithEntities(double d, float f, float f2, Entity entity2, boolean flag) {
        if (mc.player != null && mc.level != null && entity2 != null) {
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = getRotationVector(f2, f);
            Vec3 vec3d3 = vec3d.add(vec3d2.scale(d * 40.0));
            HitResult hitResult = raycast(vec3d, vec3d3, Block.COLLIDER, Fluid.NONE);
            double d2 = hitResult.getLocation().distanceToSqr(vec3d);
            AABB box = entity2.getBoundingBox().expandTowards(vec3d2.scale(d)).inflate(1.0);
            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(entity2, vec3d, vec3d3, box, entity3 -> !entity3.isSpectator() && entity3.isAlive() && entity3.isPickable(), 160.0);
            return entityHitResult == null || !flag && !(entityHitResult.getLocation().distanceToSqr(vec3d) < d2) ? hitResult : entityHitResult;
        } else {
            return BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
        }
    }

    public static boolean rayIntersectsEntity(float f, float f2, double d, Entity entity) {
        if (mc.player != null && entity != null) {
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = getRotationVector(f2, f);
            Vec3 vec3d3 = vec3d.add(vec3d2.scale(d));
            AABB box = entity.getBoundingBox();
            return box.contains(vec3d) || box.clip(vec3d, vec3d3).isPresent();
        } else {
            return false;
        }
    }

    public static boolean isYawFacing(LivingEntity livingEntity, float f) {
        return isYawFacing(livingEntity, f, 6.0);
    }

    public static boolean isYawFacing(LivingEntity livingEntity, float f, double d) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()).add(0.0, livingEntity.getBbHeight() / 2.0F, 0.0).subtract(mc.player.getEyePosition()).normalize();
            float f2 = (float)Math.toDegrees(Math.atan2(vec3d.z, vec3d.x)) - 90.0F;
            return rayIntersectsEntity(f2, f, d, livingEntity);
        } else {
            return false;
        }
    }

    public static boolean isPitchFacing(LivingEntity livingEntity, float f) {
        return isPitchFacing(livingEntity, f, 6.0);
    }

    public static boolean isPitchFacing(LivingEntity livingEntity, float f, double d) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()).add(0.0, livingEntity.getBbHeight() / 2.0F, 0.0).subtract(mc.player.getEyePosition()).normalize();
            float f2 = (float)(-Math.toDegrees(Math.atan2(vec3d.y, Math.sqrt(vec3d.x * vec3d.x + vec3d.z * vec3d.z))));
            return rayIntersectsEntity(f, f2, d, livingEntity);
        } else {
            return false;
        }
    }

    public static boolean isFacingServerRotation(LivingEntity livingEntity) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()).add(0.0, livingEntity.getBbHeight() / 2.0F, 0.0).subtract(mc.player.getEyePosition()).normalize();
            float f = (float)Math.toDegrees(Math.atan2(vec3d.z, vec3d.x)) - 90.0F;
            return rayIntersectsEntity(f, Rotation.getCameraPitch(), 3.1, livingEntity);
        } else {
            return false;
        }
    }

    public static HitResult raycastBlocks(float f, float f2, double d, boolean flag) {
        return flag ? raycastBlocks(f, f2, d, Fluid.ANY) : raycastBlocks(f, f2, d, Fluid.NONE);
    }

    public static HitResult raycastBlocks(float f, float f2, double d, Fluid fluidHandling) {
        if (mc.player != null && mc.level != null) {
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = getRotationVector(f2, f);
            Vec3 vec3d3 = vec3d.add(vec3d2.x * d, vec3d2.y * d, vec3d2.z * d);
            return mc.level.clip(new ClipContext(vec3d, vec3d3, Block.OUTLINE, fluidHandling, mc.player));
        } else {
            return BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
        }
    }

    public static Vec3 getRotationVector(float f, float f2) {
        float f3 = -f2 * (float) (Math.PI / 180.0) - (float) Math.PI;
        float f4 = -f * (float) (Math.PI / 180.0);
        float f5 = Mth.cos(f3);
        float f6 = Mth.sin(f3);
        float f7 = -Mth.cos(f4);
        float f8 = Mth.sin(f4);
        return new Vec3(f6 * f7, f8, f5 * f7);
    }

    public static Vec3 getDirection(float f, float f2) {
        float f3 = (float)Math.toRadians(f2);
        float f4 = (float)Math.toRadians(-f);
        float f5 = Mth.cos(f4);
        float f6 = Mth.sin(f4);
        float f7 = Mth.cos(f3);
        float f8 = Mth.sin(f3);
        return new Vec3(f6 * f7, -f8, f5 * f7);
    }

    public static HitResult raycast(Vec3 vec3d, Vec3 vec3d2, Block shapeType, Fluid fluidHandling) {
        AttackAura attackAura = AttackAura.getInstance();
        return Daamky.panic && ServerManager.isSpookyTime() && attackAura != null && !attackAura.getThroughWallsSetting().getValue()
            ? raycast(vec3d, vec3d2, shapeType, fluidHandling, true)
            : raycast(vec3d, vec3d2, shapeType, fluidHandling, false);
    }

    public static HitResult raycast(Vec3 vec3d, Vec3 vec3d2, Block shapeType, Fluid fluidHandling, boolean flag) {
        if (mc.level == null || mc.player == null) {
            return BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
        }

        if (!flag) {
            return mc.level.clip(new ClipContext(vec3d, vec3d2, shapeType, fluidHandling, mc.player));
        }

        Vec3 vec3d3 = vec3d;
        BlockHitResult blockHitResult = null;
        Vec3 vec3d4 = vec3d2.subtract(vec3d).normalize();

        for (int i = 0; i < 40; i++) {
            blockHitResult = mc.level.clip(new ClipContext(vec3d3, vec3d2, shapeType, fluidHandling, mc.player));
            if (blockHitResult.getType() != Type.BLOCK) {
                return blockHitResult;
            }

            BlockPos blockPos;
            VoxelShape voxelShape;
            label67: {
                BlockState blockState;
                label66: {
                    blockPos = blockHitResult.getBlockPos();
                    blockState = mc.level.getBlockState(blockPos);
                    voxelShape = blockState.getCollisionShape(mc.level, blockPos);
                    if (!voxelShape.isEmpty()) {
                        AABB box = voxelShape.bounds();
                        if (box.maxX - box.minX >= 0.99 && box.maxY - box.minY >= 0.99 && box.maxZ - box.minZ >= 0.99) {
                            break label66;
                        }
                    }

                    if (!blockState.isRedstoneConductor(mc.level, blockPos)) {
                        break label67;
                    }
                }

                net.minecraft.world.level.block.Block block = blockState.getBlock();
                if (!(block instanceof StairBlock)
                    && !(block instanceof SlabBlock)
                    && !(block instanceof FenceBlock)
                    && !(block instanceof WallBlock)
                    && !(block instanceof IronBarsBlock)
                    && !(block instanceof TrapDoorBlock)
                    && !(block instanceof DoorBlock)) {
                    return blockHitResult;
                }
            }

            if (!voxelShape.isEmpty()) {
                AABB box2 = voxelShape.bounds().move(blockPos);
                Optional optional = box2.clip(vec3d2, vec3d);
                if (!optional.isPresent()) {
                    break;
                }

                vec3d3 = ((Vec3)optional.get()).add(vec3d4.scale(0.01));
            } else {
                vec3d3 = blockHitResult.getLocation().add(vec3d4.scale(0.01));
            }

            if (vec3d3.distanceToSqr(vec3d) >= vec3d2.distanceToSqr(vec3d)) {
                break;
            }
        }

        return blockHitResult != null ? blockHitResult : BlockHitResult.miss(vec3d2, Direction.UP, BlockPos.containing(vec3d2));
    }

    public static boolean canSee(Vec3 vec3d, Vec3 vec3d2) {
        return mc.level == null ? false : raycast(vec3d, vec3d2, Block.COLLIDER, Fluid.NONE).getType() != Type.BLOCK;
    }

    public static boolean isLookingAtSafe(Entity entity, float f, float f2, double d, boolean flag) {
        return entity == null ? false : isLookingAtEntity(entity, f, f2, (float)d, flag);
    }

    public static boolean rayIntersectsBox(Entity entity, AABB box, float f, float f2, double d, boolean flag) {
        if (entity != null && mc.level != null && box != null) {
            Entity entity2 = mc.getCameraEntity();
            if (entity2 == null) {
                return false;
            }

            Vec3 vec3d = entity2.getEyePosition();
            Vec3 vec3d2 = getDirection(f, f2);
            Vec3 vec3d3 = vec3d.add(vec3d2.x * d, vec3d2.y * d, vec3d2.z * d);
            if (!flag) {
                HitResult hitResult = raycast(vec3d, vec3d3, Block.COLLIDER, Fluid.NONE);
                if (hitResult.getType() == Type.BLOCK) {
                    vec3d3 = hitResult.getLocation();
                }
            }

            return box.clip(vec3d, vec3d3).isPresent();
        } else {
            return false;
        }
    }

    public static boolean isLookingAtShrunk(Entity entity2, boolean flag, float f, float f2, double d, boolean flag2) {
        if (entity2 != null && mc.level != null) {
            Entity entity3 = mc.getCameraEntity();
            if (entity3 == null) {
                return false;
            }

            Vec3 vec3d = entity3.getEyePosition();
            Vec3 vec3d2 = getDirection(f, f2);
            Vec3 vec3d3 = vec3d.add(vec3d2.x * d, vec3d2.y * d, vec3d2.z * d);
            double d2 = d * d;
            if (!flag2) {
                HitResult hitResult = raycast(vec3d, vec3d3, Block.COLLIDER, Fluid.NONE);
                if (hitResult.getType() == Type.BLOCK) {
                    double d3 = vec3d.distanceToSqr(hitResult.getLocation());
                    if (d3 < d2) {
                        d2 = d3;
                    }
                }
            }

            AABB box = flag ? entity2.getBoundingBox().inflate(-1.0) : entity2.getBoundingBox();
            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(entity3, vec3d, vec3d3, box, entity4 -> !entity4.isSpectator() && entity4.isAlive() && entity4 == entity2, d2);
            return entityHitResult != null;
        } else {
            return false;
        }
    }
}
