package klodovka.daamky.client.util.player;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.deobf.ExactMath;
import klodovka.daamky.client.feature.component.ThrowComponent;
import klodovka.daamky.client.feature.component.WindowClickTrackerComponent;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.feature.impl.combat.AutoTotem;
import klodovka.daamky.client.feature.impl.combat.Criticals;
import klodovka.daamky.client.feature.impl.combat.aura.AttackTimer;
import klodovka.daamky.client.feature.impl.movement.Airstuck;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.math.Lerp;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.math.StopWatch;
import klodovka.daamky.client.util.network.PacketSender;
import klodovka.daamky.client.util.rotation.SensitivityUtil;
import net.minecraft.world.item.component.SwingAnimation;

public final class CombatUtil implements IMinecraft {
    public static final Random RANDOM = new Random();
    public static final StopWatch STOP_WATCH = new StopWatch();

    private CombatUtil() {
    }

    public static Vec3 clampToBox(Vec3 vec3d, AABB box) {
        return new Vec3(
            Mth.clamp(vec3d.x, box.minX, box.maxX), Mth.clamp(vec3d.y, box.minY, box.maxY), Mth.clamp(vec3d.z, box.minZ, box.maxZ)
        );
    }

    public static Vec3 applyWobble(Vec3 vec3d) {
        long l = System.currentTimeMillis();
        double d = Math.sin(l / 200.0) * 0.05 + Math.cos(l / 300.0) * 0.025;
        double d2 = Math.cos(l / 250.0) * 0.05 + Math.sin(l / 150.0) * 0.025;
        double d3 = Math.sin(l / 220.0) * 0.05;
        return vec3d.add(d, d2, d3);
    }

    public static Vec3 applyJitter(Vec3 vec3d) {
        Vec3 vec3d2 = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian()).scale(0.015);
        return vec3d.add(vec3d2);
    }

    public static Vec3 getClosestPoint(LivingEntity livingEntity) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = mc.player.getEyePosition();
            return clampToBox(vec3d, livingEntity.getBoundingBox());
        } else {
            return Vec3.ZERO;
        }
    }

    public static Vec3 getClosestPoint(Vec3 vec3d, Entity entity) {
        return clampToBox(vec3d, entity.getBoundingBox());
    }

    public static Vec3 getClosestPointOffset(Entity entity) {
        if (mc.player == null) {
            return Vec3.ZERO;
        }

        Vec3 vec3d = mc.player.getEyePosition();
        return getClosestPoint(vec3d, entity).subtract(vec3d);
    }

    public static double getDistanceToBox(Entity entity) {
        return getClosestPointOffset(entity).length();
    }

    public static double getDistanceToBox(LivingEntity livingEntity) {
        return getClosestPointOffset(livingEntity).length();
    }

    public static double getDistance(Entity entity) {
        return getDistanceToBox(entity);
    }

    public static double getDistance(LivingEntity livingEntity) {
        return getDistanceToBox(livingEntity);
    }

    public static double getRayDistance(Entity entity) {
        if (mc.player != null) {
            float f = mc.player.getYRot();
            float f2 = mc.player.getXRot();
            long l = Double.doubleToRawLongBits(getRayDistance(entity, f, f2));
            return Double.longBitsToDouble(l);
        } else {
            return Double.MAX_VALUE;
        }
    }

    public static double getRayDistance(Entity entity, float f, float f2) {
        if (entity != null && mc.player != null) {
            AttackAura attackAura = AttackAura.getInstance();
            if (attackAura != null) {
                attackAura.getAttackRange();
            } else {
                double d = 3.0;
            }

            if (attackAura != null) {
                double d2 = attackAura.getPreRangeSetting().getValue().floatValue();
            } else {
                double d3 = 0.0;
            }

            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = RaycastUtil.getDirection(f, f2);
            Vec3 vec3d3 = vec3d.add(vec3d2.scale(100.0));
            return entity.getBoundingBox()
                .inflate(entity.getPickRadius())
                .clip(vec3d, vec3d3)
                .map(vec3d::distanceTo)
                .orElseGet(() -> getClosestPoint(vec3d, entity).distanceTo(vec3d));
        } else {
            return Double.MAX_VALUE;
        }
    }

    public static Vec3 getAimPoint(LivingEntity livingEntity, float f) {
        if (mc.player != null && livingEntity != null) {
            double d = Mth.clamp(mc.player.getEyeY() - livingEntity.getEyeY(), livingEntity.getBbHeight() / 4.0, livingEntity.getBbHeight() / 3.0)
                / (mc.player.isFallFlying() ? 10.0 : (!mc.options.keyJump.isDown() && mc.player.onGround() ? (livingEntity.isShiftKeyDown() ? 0.8F : 0.6F) : 1.0F));
            Vec3 vec3d = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()).add(0.0, d, 0.0);
            return vec3d.add(f, f / 2.0F, f);
        } else {
            return Vec3.ZERO;
        }
    }

    public static Vector4f getRotationsTo(Entity entity) {
        return getRotationsTo(entity, 3.1F, true);
    }

    public static Vector4f getRotationsTo(Entity entity, float f, boolean flag) {
        if (mc.player != null && entity != null) {
            Vec3 vec3d = AimPointUtil.getAimPoint(entity, f, flag);
            Vec3 vec3d2 = vec3d.subtract(mc.player.getEyePosition()).normalize();
            float f2 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec3d2.z, vec3d2.x)) - 90.0);
            float f3 = (float)(-Math.toDegrees(Math.atan2(vec3d2.y, Math.sqrt(vec3d2.x * vec3d2.x + vec3d2.z * vec3d2.z))));
            float f4 = Mth.wrapDegrees(f2 - mc.player.getYRot());
            float f5 = f3 - mc.player.getXRot();
            return new Vector4f(f2, f3, f4, f5);
        } else {
            return new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    public static Vector4f getClosestRotations(LivingEntity livingEntity) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = getClosestPoint(livingEntity).subtract(mc.player.getEyePosition());
            float f = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec3d.z, vec3d.x)) - 90.0);
            float f2 = (float)(-Math.toDegrees(Math.atan2(vec3d.y, Math.sqrt(vec3d.x * vec3d.x + vec3d.z * vec3d.z))));
            float f3 = Mth.wrapDegrees(f - Rotation.getCameraYaw());
            float f4 = f2 - Rotation.getCameraPitch();
            return new Vector4f(f, f2, f3, f4);
        } else {
            return new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    public static boolean isInAttackRange(Entity entity, double d, boolean flag) {
        if (entity != null) {
            if (mc.player != null) {
                float f = mc.player.getYRot();
                float f2 = mc.player.getXRot();
                AttackAura attackAura = AttackAura.getInstance();
                if (attackAura != null && attackAura.isHitSharedVehicle() && mc.player.isPassenger()) {
                    Entity entity2 = entity.getRootVehicle();
                    Entity entity3 = mc.player.getRootVehicle();
                    if (entity2 == entity3) {
                        AABB box = entity.getBoundingBox();
                        double d2 = entity.getPickRadius();
                        AABB box2 = box.inflate(d2);
                        return RaycastUtil.rayIntersectsBox(entity, box2, f, f2, d, flag);
                    }
                }

                return RaycastUtil.isLookingAtSafe(entity, f, f2, d, flag);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean isLookingAt(LivingEntity livingEntity, double d) {
        if (mc.player != null) {
            if (livingEntity != null) {
                float f = Mth.wrapDegrees(mc.player.getYRot());
                float f2 = mc.player.getXRot();
                float f3 = (float)d;
                return RaycastUtil.isLookingAt(livingEntity, f, f2, f3, true);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean canAttack(
        LivingEntity livingEntity, boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5, long l, float f, boolean flag6
    ) {
        if (flag2 && livingEntity != null) {
            double d = getRayDistance(livingEntity);
            double d2 = f;
            if (d > d2) {
                return false;
            }
        }

        if (AttackTimer.hasCooldownPassed(l)) {
            if (!WindowClickTrackerComponent.getInstance().isInteracting()) {
                boolean flag7 = CriticalUtil.isBestMoment(flag4, flag3, flag5);
                boolean flag8 = !flag7;
                boolean flag9;
                if (flag) {
                    if (flag8) {
                        flag9 = flag7;
                    } else {
                        double d3 = f;
                        boolean flag10 = isInAttackRange(livingEntity, d3, flag6);
                        if (flag10) {
                            flag9 = flag7;
                        } else {
                            flag9 = flag10;
                        }
                    }
                } else {
                    flag9 = flag7;
                }

                return flag9;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean canAttack(LivingEntity livingEntity, boolean flag, boolean flag2, boolean flag3, boolean flag4, long l, float f, boolean flag5) {
        return canAttack(livingEntity, flag, true, flag2, flag3, flag4, l, f, flag5);
    }

    public static boolean canAttack(LivingEntity livingEntity, boolean flag, boolean flag2, boolean flag3, boolean flag4, long l, float f) {
        return canAttack(livingEntity, flag, true, flag2, flag3, flag4, l, f, true);
    }

    public static boolean isCooldownReady() {
        return mc.player == null ? false : mc.player.getAttackStrengthScale(1.5F) >= 0.93F;
    }

    public static long getAttackDelay() {
        return AttackTimer.getCooldownMs();
    }

    public static boolean isAttackReady() {
        return AttackTimer.isReady();
    }

    public static boolean isAttackReady(long l) {
        return AttackTimer.hasCooldownPassed(l);
    }

    public static StopWatch getAttackTimer() {
        return AttackTimer.getTimer();
    }

    public static double getCeilingGap(int i) {
        if (mc.level != null) {
            if (mc.player == null) {
                return 1.0;
            }

            long l;
            label44: {
                Vec3 vec3d = mc.player.getEyePosition();
                float f = mc.player.getBbWidth();
                Vec3[] vec3ds = new Vec3[4];
                float f2 = ExactMath.add(ExactMath.multiply(f, 0.5F), -0.01F);
                double d = Float.intBitsToFloat(Integer.MIN_VALUE ^ Float.floatToRawIntBits(f2));
                Vec3 vec3d2 = vec3d.add(d, 0.0, d);
                Array.set(vec3ds, 0, vec3d2);
                double d2 = f2;
                Vec3 vec3d3 = vec3d.add(d2, 0.0, d2);
                Array.set(vec3ds, 1, vec3d3);
                Vec3 vec3d4 = vec3d.add(d2, 0.0, d);
                Array.set(vec3ds, 2, vec3d4);
                Vec3 vec3d5 = vec3d.add(d, 0.0, d2);
                Array.set(vec3ds, 3, vec3d5);
                Iterator iterator2 = Arrays.asList(vec3ds).iterator();
                boolean flag = iterator2.hasNext();
                double d3 = i;
                double d4 = ExactMath.add(d3, d3);
                if (flag) {
                    double d5 = 0 - i;
                    long l2 = 4643176031446892544L;
                    long l3 = -4589168020290535424L;
                    long l4 = Double.doubleToRawLongBits(d4);

                    while (true) {
                        Vec3 vec3d6 = (Vec3)iterator2.next();
                        ClientLevel clientWorld = mc.level;
                        Vec3 vec3d7 = vec3d6.add(0.0, d5, 0.0);
                        Block shapeType = Block.VISUAL;
                        Fluid fluidHandling = Fluid.ANY;
                        LocalPlayer clientPlayerEntity = mc.player;
                        ClipContext raycastContext = new ClipContext(vec3d6, vec3d7, shapeType, fluidHandling, clientPlayerEntity);
                        BlockHitResult blockHitResult = clientWorld.clip(raycastContext);
                        ClientLevel clientWorld2 = mc.level;
                        Vec3 vec3d8 = vec3d6.add(0.0, d3, 0.0);
                        Block shapeType2 = Block.VISUAL;
                        Fluid fluidHandling2 = Fluid.ANY;
                        LocalPlayer clientPlayerEntity2 = mc.player;
                        ClipContext raycastContext2 = new ClipContext(vec3d6, vec3d8, shapeType2, fluidHandling2, clientPlayerEntity2);
                        BlockHitResult blockHitResult2 = clientWorld2.clip(raycastContext2);
                        double d6 = blockHitResult2.getLocation().y;
                        if (Double.longBitsToDouble(l2) > d6) {
                            l2 = Double.doubleToRawLongBits(blockHitResult2.getLocation().y);
                        }

                        double d7 = blockHitResult.getLocation().y;
                        double d8 = Double.longBitsToDouble(l3);
                        if (d7 > d8) {
                            l3 = Double.doubleToRawLongBits(blockHitResult.getLocation().y);
                        }

                        boolean flag2 = iterator2.hasNext();
                        double d9 = Double.longBitsToDouble(l2);
                        double d10 = Double.longBitsToDouble(l3);
                        d4 = ExactMath.subtract(d9, d10);
                        double d11 = Double.longBitsToDouble(l4);
                        if (d4 < d11) {
                            if (!flag2) {
                                break;
                            }
                        } else {
                            d4 = d11;
                            if (!flag2) {
                                l = Double.doubleToRawLongBits(d4);
                                break label44;
                            }
                        }

                        l4 = Double.doubleToRawLongBits(d4);
                    }
                }

                l = Double.doubleToRawLongBits(d4);
            }

            double d12 = mc.player.getBbHeight();
            return Double.longBitsToDouble(Double.doubleToRawLongBits(ExactMath.subtract(Double.longBitsToDouble(l), d12)));
        } else {
            return 1.0;
        }
    }

    public static boolean isUnderCeiling() {
        double d = getCeilingGap(3);
        return d == 1.2F || d == 1.2625F || d == 0.70000005F;
    }

    public static boolean isUnderLowCeiling() {
        return getCeilingGap(2) == 0.20000005F;
    }

    public static boolean attack(LivingEntity livingEntity, Runnable runnable, Runnable runnable2, Runnable runnable3, Runnable runnable4, InteractionHand hand) {
        AttackAura attackAura = AttackAura.getInstance();
        boolean flag;
        if (attackAura != null) {
            flag = attackAura.getRotationMode().is("zaporozhets");
        } else {
            flag = false;
        }

        boolean flag2 = Airstuck.getInstance().enabled();
        boolean flag3;
        if (flag) {
            flag3 = true;
        } else {
            flag3 = flag2;
        }

        double d = attackAura.getAttackRange();
        boolean flag4 = attackAura.getThroughWallsSetting().getValue();
        return !flag3 ? attack(livingEntity, runnable, runnable2, runnable3, runnable4, hand, false, d, flag4) : attack(livingEntity, runnable, runnable2, runnable3, runnable4, hand, true, d, flag4);
    }

    public static boolean attack(
        LivingEntity livingEntity, Runnable runnable, Runnable runnable2, Runnable runnable3, Runnable runnable4, InteractionHand hand, boolean flag, double d, boolean flag2
    ) {
        LocalPlayer clientPlayerEntity = mc.player;
        boolean flag3 = runnable2 == null;
        boolean flag4 = runnable4 != null;
        boolean flag5 = runnable3 == null;
        boolean flag6 = flag;
        boolean flag7 = runnable != null;
        boolean flag8 = livingEntity != null;
        if (clientPlayerEntity != null) {
            if (mc.gameMode == null) {
                return false;
            }

            if (flag8) {
                if (flag7) {
                    runnable.run();
                }

                label87: {
                    label74: {
                        if (isInAttackRange(livingEntity, d, flag2)) {
                            if (flag5) {
                                break label74;
                            }
                        } else {
                            if (!flag6) {
                                break label87;
                            }

                            if (flag5) {
                                break label74;
                            }
                        }

                        runnable3.run();
                    }

                    MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
                    LocalPlayer clientPlayerEntity2 = mc.player;
                    clientPlayerInteractionManager.attack(clientPlayerEntity2, livingEntity);
                    mc.player.swing(hand, SwingAnimation.DEFAULT, false);
                    CriticalUtil.delayInitialized = false;
                    if (flag4) {
                        runnable4.run();
                    }

                    AttackTimer.onAttack();
                }

                if (!flag3) {
                    runnable2.run();
                    return true;
                } else {
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean isCritReady(LivingEntity livingEntity, float f) {
        if (mc.player != null) {
            if (livingEntity != null) {
                long l = AttackTimer.getAttackOffset();
                if (canAttack(livingEntity, false, false, false, false, false, l, f, true)) {
                    if (!mc.player.onGround()) {
                        LocalPlayer clientPlayerEntity = mc.player;
                        TagKey tagKey = FluidTags.WATER;
                        if (!clientPlayerEntity.isEyeInFluid(tagKey)) {
                            double d = mc.player.getDeltaMovement().y;
                            return 0.0030162615090425808 >= d;
                        } else {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean isMovingTowards(Entity entity) {
        if (mc.player == null) {
            return false;
        }

        Vec3 vec3d = mc.player.getDeltaMovement();
        Vec3 vec3d2 = new Vec3(entity.getX(), entity.getY(), entity.getZ()).subtract(new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        return vec3d.x * vec3d2.x + vec3d.z * vec3d2.z > 0.0;
    }

    public static Runnable[] getSprintResetActions(boolean flag) {
        Runnable[] runnables = new Runnable[2];
        Runnable runnable = () -> {};
        Array.set(runnables, 0, runnable);
        Runnable runnable2 = () -> {};
        Array.set(runnables, 1, runnable2);
        LocalPlayer clientPlayerEntity = mc.player;
        if (flag) {
            if (clientPlayerEntity != null && mc.player.connection != null) {
                if (mc.player.isSwimming()) {
                    mc.player.isSprinting();
                    return runnables;
                }

                LocalPlayer clientPlayerEntity2 = mc.player;
                TagKey tagKey = FluidTags.WATER;
                if (clientPlayerEntity2.isEyeInFluid(tagKey)) {
                    mc.player.isSprinting();
                    return runnables;
                }

                LocalPlayer clientPlayerEntity3 = mc.player;
                TagKey tagKey2 = FluidTags.LAVA;
                if (clientPlayerEntity3.isEyeInFluid(tagKey2)) {
                    mc.player.isSprinting();
                    return runnables;
                }

                if (mc.player.isFallFlying()) {
                    mc.player.isSprinting();
                    return runnables;
                }

                if (mc.player.isSprinting()) {
                    Runnable runnable3 = () -> {
                        mc.player.setSprinting(false);
                        mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.STOP_SPRINTING));
                    };
                    Array.set(runnables, 0, runnable3);
                    Runnable runnable4 = () -> {
                        mc.player.setSprinting(true);
                        mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.START_SPRINTING));
                    };
                    Array.set(runnables, 1, runnable4);
                    return runnables;
                }
            }
        } else if (clientPlayerEntity != null && mc.player.connection != null) {
            if (mc.player.isSwimming()) {
                mc.player.isSprinting();
                return runnables;
            }

            LocalPlayer clientPlayerEntity4 = mc.player;
            TagKey tagKey3 = FluidTags.WATER;
            if (clientPlayerEntity4.isEyeInFluid(tagKey3)) {
                mc.player.isSprinting();
                return runnables;
            }

            LocalPlayer clientPlayerEntity5 = mc.player;
            TagKey tagKey4 = FluidTags.LAVA;
            if (clientPlayerEntity5.isEyeInFluid(tagKey4)) {
                mc.player.isSprinting();
                return runnables;
            }

            mc.player.isFallFlying();
            mc.player.isSprinting();
            return runnables;
        }

        return runnables;
    }

    public static double getRotationDistance(LivingEntity livingEntity) {
        Vector4f vector4f = getRotationsTo(livingEntity);
        return Math.sqrt(vector4f.z * vector4f.z + vector4f.w * vector4f.w);
    }

    public static double getLookRotationDistance(LivingEntity livingEntity) {
        Vector4f vector4f = getLookRotations(livingEntity);
        return Math.sqrt(vector4f.z * vector4f.z + vector4f.w * vector4f.w);
    }

    public static double getCenterRotationDistance(LivingEntity livingEntity) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = new Vec3(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()).subtract(mc.player.getEyePosition()).normalize();
            float f = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec3d.z, vec3d.x)) - 90.0);
            float f2 = (float)(-Math.toDegrees(Math.atan2(vec3d.y, Math.sqrt(vec3d.x * vec3d.x + vec3d.z * vec3d.z))));
            float f3 = Mth.wrapDegrees(f - Rotation.getCameraYaw());
            float f4 = f2 - Rotation.getCameraPitch();
            return Math.sqrt(f3 * f3 + f4 * f4);
        } else {
            return 0.0;
        }
    }

    public static Vec3 getServerLookVector() {
        float f = (float)Math.toRadians(Rotation.getCameraYaw());
        float f2 = (float)Math.toRadians(Rotation.getCameraPitch());
        double d = -Math.cos(f2) * Math.sin(f);
        double d2 = -Math.sin(f2);
        double d3 = Math.cos(f2) * Math.cos(f);
        return new Vec3(d, d2, d3);
    }

    public static Vec3 getLookVector() {
        float f = (float)Math.toRadians(Mth.wrapDegrees(mc.player.getYRot()));
        float f2 = (float)Math.toRadians(mc.player.getXRot());
        double d = -Math.cos(f2) * Math.sin(f);
        double d2 = -Math.sin(f2);
        double d3 = Math.cos(f2) * Math.cos(f);
        return new Vec3(d, d2, d3);
    }

    public static Vector4f getLookRotations(LivingEntity livingEntity) {
        if (mc.player != null && livingEntity != null) {
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = getServerLookVector();
            double d = mc.player.distanceTo(livingEntity);
            Vec3 vec3d3 = vec3d.add(vec3d2.scale(d));
            Vec3 vec3d4 = clampToBox(vec3d3, livingEntity.getBoundingBox().inflate(-0.1F));
            Vec3 vec3d5 = vec3d4.subtract(vec3d);
            float f = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec3d5.z, vec3d5.x)) - 90.0);
            float f2 = (float)(-Math.toDegrees(Math.atan2(vec3d5.y, Math.sqrt(vec3d5.x * vec3d5.x + vec3d5.z * vec3d5.z))));
            float f3 = Mth.wrapDegrees(f - Rotation.getCameraYaw());
            float f4 = f2 - Rotation.getCameraPitch();
            return new Vector4f(f, f2, f3, f4);
        } else {
            return new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    public static double getLookDistance(LivingEntity livingEntity) {
        return getLookRotationDistance(livingEntity);
    }

    public static boolean randomBoolean() {
        return RANDOM.nextInt(2) == 1;
    }

    public static float randomFloat(float f, float f2) {
        return RANDOM.nextFloat(f, f2);
    }

    public static double randomDouble(double d, double d2) {
        return RANDOM.nextDouble(d, d2);
    }

    public static int randomInt(int i, int i2) {
        return RANDOM.nextInt(i, i2);
    }

    public static long randomLong(long l, long l2) {
        return RANDOM.nextLong(l, l2);
    }

    public static float randomFloat() {
        return randomFloat(0.0F, 1.0F);
    }

    public static int randomSign() {
        return randomBoolean() ? 1 : -1;
    }

    public static float randomLerp(float f, float f2) {
        return Lerp.lerp(f2, f, RANDOM.nextFloat());
    }

    public static AttackAura.AttackHooks createSnapAttack(boolean flag, LivingEntity livingEntity, float f, float f2) {
        if (livingEntity != null && flag && mc.player != null) {
            float f3 = mc.player.getYRot();
            float f4 = mc.player.getXRot();
            float f5 = ExactMath.add(Mth.wrapDegrees(f3), 180.0F);
            int i;
            if (f5 > 100.0F && 200.0F > f5) {
                i = -1035468800;
            } else if (f5 >= 200.0F) {
                if (240.0F > f5) {
                    i = 1112014848;
                } else {
                    i = 1103626240;
                }
            } else {
                i = 1103626240;
            }

            Float floatValue = f3;
            Float floatValue2 = f4;
            float f6 = floatValue;
            float f7 = floatValue2;
            Runnable runnable = () -> sendRotation(f6 + 0.01F, f7 + 0.01F);
            Float floatValue3 = f;
            float f8 = Float.intBitsToFloat(i);
            Float floatValue4 = ExactMath.add(f3, f8);
            Float floatValue5 = f2;
            Float floatValue6 = Float.intBitsToFloat(Float.floatToRawIntBits(f4) ^ Integer.MIN_VALUE);
            float f9 = floatValue3;
            float f10 = floatValue4;
            float f11 = floatValue5;
            float f12 = floatValue6;
            Runnable runnable2 = () -> {
                for (float f13 = 0.2F; f13 < 1.0F; f13 += 0.2F) {
                    sendRotation(Mth.lerp(f13, f9, f10) + randomLerp(-5.0F, 5.0F), Mth.lerp(f13, f11, f12) + randomLerp(-5.0F, 5.0F));
                }

                sendRotation(f10 + randomLerp(-0.001F, 0.001F), f12 + randomLerp(-0.001F, 0.001F));
            };
            return new AttackAura.AttackHooks(runnable2, runnable);
        } else {
            return AttackAura.AttackHooks.NONE;
        }
    }

    public static AttackAura.AttackHooks createRotationPackets(boolean flag, LivingEntity livingEntity) {
        if (flag) {
            Runnable runnable = () -> PacketSender.sendSilent(
                new PosRot(
                    mc.player.getX(),
                    mc.player.getY(),
                    mc.player.getZ(),
                    mc.player.getYRot(),
                    mc.player.getXRot(),
                    mc.player.onGround(),
                    mc.player.horizontalCollision
                )
            );
            Runnable runnable2 = () -> {
                Vector4f vector4f = getRotationsTo(livingEntity);
                float f = SensitivityUtil.snapDelta(mc.player.getYRot() + vector4f.z + randomLerp(-0.02F, 0.02F));
                float f2 = SensitivityUtil.snapDelta(mc.player.getXRot() + vector4f.w + randomLerp(-0.02F, 0.02F));
                Criticals criticals = Criticals.getInstance();
                boolean flag2;
                if (criticals != null) {
                    flag2 = criticals.isEnabled();
                } else {
                    flag2 = false;
                }

                float f3 = flag2 && !mc.player.onGround() ? 1.0E-6F : 0.0F;
                PacketSender.sendSilent(
                    new PosRot(mc.player.getX(), mc.player.getY() + f3, mc.player.getZ(), f, f2, mc.player.onGround(), mc.player.horizontalCollision)
                );
            };
            return new AttackAura.AttackHooks(runnable2, runnable);
        } else {
            return AttackAura.AttackHooks.NONE;
        }
    }

    public static AttackAura.AttackHooks createShieldBreakSwap(LivingEntity livingEntity, boolean flag) {
        if (flag && livingEntity instanceof Player playerEntity) {
            Item item = playerEntity.getMainHandItem().getItem();
            Item item2 = Items.SHIELD;
            if (item != item2) {
                Item item3 = playerEntity.getOffhandItem().getItem();
                Item item4 = Items.SHIELD;
                if (item3 != item4) {
                    return AttackAura.AttackHooks.NONE;
                }
            }

            Slot slot = InventoryUtil.findAxe();
            if (slot != null) {
                int i = InventoryUtil.toHotbarIndex(slot.index);
                if (i != -1) {
                    int i2 = InventoryUtil.getSelectedSlot();
                    if (i != i2) {
                        Runnable runnable = () -> {
                            mc.player.connection.send(new ServerboundSetCarriedItemPacket(i2));
                            ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(i2);
                        };
                        Runnable runnable2 = () -> {
                            mc.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                            ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(i);
                        };
                        return new AttackAura.AttackHooks(runnable2, runnable);
                    }

                    return AttackAura.AttackHooks.NONE;
                }

                return AttackAura.AttackHooks.NONE;
            }
        }

        return AttackAura.AttackHooks.NONE;
    }

    public static AttackAura.AttackHooks createOffhandSwap(boolean flag) {
        boolean flag2 = mc.player.isSprinting();
        boolean flag3 = AutoTotem.getInstance().isInDanger();
        Slot slot = InventoryUtil.findBestDamageWeapon();
        if (!flag2) {
            boolean flag4 = false;
            if (flag && slot != null && !flag3) {
                Runnable runnable = () -> swapToOffhand(slot.index);
                Runnable runnable2 = () -> swapToOffhand(slot.index);
                return new AttackAura.AttackHooks(runnable2, runnable);
            }
        }

        return AttackAura.AttackHooks.NONE;
    }

    public static AttackAura.AttackHooks createMovementStop() {
        Input playerInput = ServerInputTracker.getLastInput();
        boolean flag;
        if (!playerInput.forward()) {
            if (playerInput.backward()) {
                flag = true;
            } else if (playerInput.left()) {
                flag = true;
            } else {
                flag = playerInput.right();
            }
        } else {
            flag = true;
        }

        if (ServerInputTracker.isInputSentThisTick()) {
            return AttackAura.AttackHooks.NONE;
        } else if (mc.player.getVehicle() instanceof AbstractBoat && flag) {
            boolean flag2 = playerInput.jump();
            boolean flag3 = playerInput.shift();
            boolean flag4 = playerInput.sprint();
            Input playerInput2 = new Input(false, false, false, false, flag2, flag3, flag4);
            Runnable runnable = () -> {};
            Runnable runnable2 = () -> ServerInputTracker.sendInput(playerInput2);
            return new AttackAura.AttackHooks(runnable2, runnable);
        } else {
            return AttackAura.AttackHooks.NONE;
        }
    }

    private static void sendRotation(float f, float f2) {
        mc.player
            .connection
            .send(new PosRot(mc.player.position(), f, Mth.clamp(f2, -90.0F, 90.0F), mc.player.onGround(), mc.player.horizontalCollision));
    }

    public static Slot findBestOffhandSlot() {
        AbstractContainerMenu screenHandler = mc.player.containerMenu;
        InventoryMenu playerScreenHandler2 = mc.player.inventoryMenu;
        if (screenHandler == playerScreenHandler2) {
            double d = InventoryUtil.getAttackDamage(mc.player.getOffhandItem());
            int i = InventoryUtil.getSelectedSlot();
            Iterator iterator2 = InventoryUtil.getPlayerSlots().iterator();
            long l = Double.doubleToRawLongBits(d);
            Slot slot = null;

            while (iterator2.hasNext()) {
                Slot slot2 = (Slot)iterator2.next();
                int i2 = InventoryUtil.toHotbarIndex(slot2.index);
                if (i != i2) {
                    double d2 = InventoryUtil.getAttackDamage(slot2.getItem());
                    if (!(Double.longBitsToDouble(l) >= d2)) {
                        l = Double.doubleToRawLongBits(d2);
                        slot = slot2;
                    }
                }
            }

            return slot;
        } else {
            return null;
        }
    }

    private static void swapToOffhand(int i) {
        ThrowComponent throwComponent = ThrowComponent.getInstance();
        boolean flag = ProtocolUtil.isOlderThan("26.2");
        if (throwComponent != null && !flag) {
            InteractionHand hand = InteractionHand.OFF_HAND;
            throwComponent.swapToHand(i, hand);
        } else {
            AbstractContainerMenu screenHandler = mc.player.containerMenu;
            Input playerInput2 = mc.player.input.keyPresses;
            Input playerInput3 = Input.EMPTY;
            int i2;
            if (playerInput2.equals(playerInput3)) {
                i2 = 16777216;
            } else {
                i2 = 0;
                ClientPacketListener clientPlayNetworkHandler = mc.player.connection;
                Input playerInput4 = Input.EMPTY;
                ServerboundPlayerInputPacket playerInputC2SPacket = new ServerboundPlayerInputPacket(playerInput4);
                clientPlayNetworkHandler.send(playerInputC2SPacket);
            }

            MultiPlayerGameMode clientPlayerInteractionManager = mc.gameMode;
            int i3 = screenHandler.containerId;
            ContainerInput slotActionType = ContainerInput.SWAP;
            LocalPlayer clientPlayerEntity = mc.player;
            clientPlayerInteractionManager.handleContainerInput(i3, i, 40, slotActionType, clientPlayerEntity);
            ClientPacketListener clientPlayNetworkHandler2 = mc.player.connection;
            int i4 = screenHandler.containerId;
            ServerboundContainerClosePacket closeHandledScreenC2SPacket = new ServerboundContainerClosePacket(i4);
            clientPlayNetworkHandler2.send(closeHandledScreenC2SPacket);
            if ((byte)(i2 >>> 24 & 0xFF & 1) == 0) {
                ClientPacketListener clientPlayNetworkHandler3 = mc.player.connection;
                ServerboundPlayerInputPacket playerInputC2SPacket2 = new ServerboundPlayerInputPacket(playerInput2);
                clientPlayNetworkHandler3.send(playerInputC2SPacket2);
            }
        }
    }
}
