package klodovka.daamky.client.util.combat;

import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.feature.component.TargetComponent;
import klodovka.daamky.client.feature.impl.combat.AttackAura;
import klodovka.daamky.client.util.IMinecraft;
import klodovka.daamky.client.util.player.AimPointUtil;
import klodovka.daamky.client.util.player.CombatUtil;
import klodovka.daamky.client.util.player.InventoryUtil;
import klodovka.daamky.client.util.player.RaycastUtil;
import klodovka.daamky.client.util.rotation.RotationUtil;

public final class CrystalPlacementUtil implements IMinecraft {
    private CrystalPlacementUtil() {
    }

    public static CrystalPlacementUtil.PlacePosition findNearestPlacePos(Item item, Predicate<BlockPos> predicate) {
        Vec3 vec3d = mc.player.getEyePosition();
        BlockPos blockPos = BlockPos.containing(vec3d);
        CrystalPlacementUtil.PlacePosition placePosition = null;
        double d = Double.MAX_VALUE;

        for (BlockPos blockPos2 : BlockPos.betweenClosed(blockPos.offset(-4, -4, -4), blockPos.offset(4, 3, 4))) {
            double d2 = vec3d.distanceToSqr(Vec3.atCenterOf(blockPos2));
            if (d2 < d && canPlaceItem(blockPos2, item) && mc.level.getFluidState(blockPos2).isEmpty()) {
                BlockPos blockPos3 = blockPos2.immutable();
                if (predicate.test(blockPos3)) {
                    BlockHitResult blockHitResult = getPlaceHit(blockPos3, false);
                    if (blockHitResult != null) {
                        d = d2;
                        placePosition = new CrystalPlacementUtil.PlacePosition(blockPos3, blockHitResult);
                    }
                }
            }
        }

        return placePosition;
    }

    public static LivingEntity findTarget() {
        AttackAura attackAura = AttackAura.getInstance();
        if (attackAura != null && attackAura.isEnabled() && isValidTarget(attackAura.getCurrentTarget())) {
            return attackAura.getCurrentTarget();
        }

        LivingEntity livingEntity = TargetComponent.getCurrentTarget();
        if (isValidTarget(livingEntity)) {
            return livingEntity;
        }

        Vec3 vec3d = mc.player.getEyePosition();
        Vec3 vec3d2 = mc.player.getViewVector(1.0F);
        Player playerEntity = null;
        double d = Double.MAX_VALUE;

        for (Player playerEntity2 : mc.level.players()) {
            if (isEnemyPlayer(playerEntity2)) {
                double d2 = mc.player.distanceTo(playerEntity2);
                if (!(d2 > 10.0)) {
                    double d3 = vec3d2.dot(playerEntity2.position().subtract(vec3d).normalize());
                    if (!(d3 < 0.0) || !(d2 > 3.5)) {
                        double d4 = d2 + (1.0 - d3) * 4.0;
                        if (!(d4 >= d)) {
                            d = d4;
                            playerEntity = playerEntity2;
                        }
                    }
                }
            }
        }

        return playerEntity;
    }

    public static boolean isValidTarget(LivingEntity livingEntity) {
        return livingEntity != null && livingEntity.isAlive() && mc.player.distanceTo(livingEntity) <= 10.0F;
    }

    private static boolean isEnemyPlayer(Player playerEntity) {
        return playerEntity != mc.player
            && playerEntity.isAlive()
            && !playerEntity.isSpectator()
            && !playerEntity.isCreative()
            && !Daamky.getInstance().getFriendManager().isFriend(playerEntity.getGameProfile().name());
    }

    public static boolean isInteractable(BlockPos blockPos, LivingEntity livingEntity) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        double d = mc.player.blockInteractionRange();
        Vec3 vec3d = mc.player.getEyePosition();
        boolean flag = vec3d.distanceToSqr(CombatUtil.clampToBox(vec3d, new AABB(blockPos))) <= d * d;
        if (blockState.is(Blocks.RESPAWN_ANCHOR)) {
            return flag;
        }

        Vec3 vec3d2 = Vec3.atCenterOf(blockPos);
        boolean flag2 = vec3d2.distanceToSqr(CombatUtil.clampToBox(vec3d2, livingEntity.getBoundingBox())) <= 25.0;
        return flag2 && flag && blockState.canBeReplaced();
    }

    public static CrystalPlacementUtil.CrystalAttack findCrystalToAttack(LivingEntity livingEntity, CrystalPlacementUtil.DamageLimits damageLimits, BlockPos blockPos, IntSet intSet) {
        double d = mc.player.entityInteractionRange();
        float f = getEffectiveHealth();
        CrystalPlacementUtil.CrystalAttack crystalAttack = null;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal endCrystalEntity && endCrystalEntity.isAlive() && !intSet.contains(endCrystalEntity.getId())) {
                BlockHitResult blockHitResult = findTopFaceHit(endCrystalEntity.blockPosition().below(), endCrystalEntity.getBoundingBox());
                Vec3 vec3d = blockHitResult != null ? blockHitResult.getLocation() : findVisibleBoxPoint(endCrystalEntity.getBoundingBox(), d);
                if (vec3d != null) {
                    boolean flag = endCrystalEntity.blockPosition().equals(blockPos);
                    CrystalPlacementUtil.ExplosionDamage explosionDamage = calculateExplosionDamage(endCrystalEntity.position(), livingEntity);
                    boolean flag2 = explosionDamage.selfDamage() <= damageLimits.maxSelfDamage() && explosionDamage.selfDamage() < f - 0.5F;
                    if (flag && flag2) {
                        return new CrystalPlacementUtil.CrystalAttack(endCrystalEntity, vec3d, explosionDamage);
                    }

                    if (isSafeForSelf(explosionDamage, livingEntity, damageLimits) && (crystalAttack == null || explosionDamage.isBetterThan(crystalAttack.damage()))) {
                        crystalAttack = new CrystalPlacementUtil.CrystalAttack(endCrystalEntity, vec3d, explosionDamage);
                    }
                }
            }
        }

        return crystalAttack;
    }

    private static Vec3 findVisibleBoxPoint(AABB box, double d) {
        Vec3 vec3d = mc.player.getEyePosition();
        if (vec3d.distanceToSqr(CombatUtil.clampToBox(vec3d, box)) > d * d) {
            return null;
        }

        AABB box2 = box.deflate(0.05);
        Vec3 vec3d2 = CombatUtil.clampToBox(vec3d, box2);
        if (!RaycastUtil.canSee(vec3d, vec3d2)) {
            vec3d2 = null;
            double d2 = Double.MAX_VALUE;
            int i = 0;
            int i2 = 0;
            int i3 = 0;

            while (true) {
                label49: {
                    if (i3 <= 4) {
                        if (i != 0 && i != 4 && i2 != 0 && i2 != 4 && i3 != 0 && i3 != 4) {
                            break label49;
                        }
                    } else {
                        if (++i2 <= 4) {
                            i3 = 0;
                            continue;
                        }

                        if (++i > 4) {
                            if (vec3d2 == null) {
                                return null;
                            }
                            break;
                        }

                        i2 = 0;
                        i3 = 0;
                    }

                    Vec3 vec3d3 = new Vec3(
                        box2.minX + (box2.maxX - box2.minX) * i / 4.0,
                        box2.minY + (box2.maxY - box2.minY) * i2 / 4.0,
                        box2.minZ + (box2.maxZ - box2.minZ) * i3 / 4.0
                    );
                    double d3 = vec3d.distanceToSqr(vec3d3);
                    if (!(d3 >= d2) && RaycastUtil.canSee(vec3d, vec3d3)) {
                        d2 = d3;
                        vec3d2 = vec3d3;
                    }
                }

                i3++;
            }
        }

        double d4 = box.clip(vec3d, vec3d2).map(vec3d::distanceTo).orElse(0.0);
        return d4 <= d ? vec3d2 : null;
    }

    public static CrystalPlacementUtil.PlacementResult findBestCrystalPlacement(
        LivingEntity livingEntity, boolean flag, CrystalPlacementUtil.DamageLimits damageLimits, IntSet intSet, int i, boolean flag2
    ) {
        if (InventoryUtil.countItem(Items.END_CRYSTAL) == 0) {
            return null;
        }

        boolean flag3 = InventoryUtil.countItem(Items.OBSIDIAN) > 0;
        boolean flag4 = i > 0;
        Vec3 vec3d = getPredictedOffset(livingEntity, i);
        BlockPos blockPos = BlockPos.containing(livingEntity.position().add(vec3d));
        int i2 = flag4 ? 2 + getAirDepthBelow(blockPos) : 2;
        CrystalPlacementUtil.PlacementResult placementResult = null;
        CrystalPlacementUtil.PlacementResult placementResult2 = null;

        for (BlockPos blockPos2 : BlockPos.betweenClosed(blockPos.offset(-3, -i2, -3), blockPos.offset(3, 1, 3))) {
            CrystalPlacementUtil.PlacementResult placementResult3 = evaluateCrystalPosition(blockPos2.immutable(), livingEntity, vec3d, flag3, flag, damageLimits, intSet);
            if (placementResult3 != null) {
                boolean flag5;
                CrystalPlacementUtil.PlacementResult placementResult4;
                if (placementResult3.supportHit() != null) {
                    flag5 = true;
                    placementResult4 = placementResult2;
                } else {
                    flag5 = false;
                    placementResult4 = placementResult;
                }

                CrystalPlacementUtil.PlacementResult placementResult5 = placementResult4;
                if (placementResult5 == null || placementResult3.damage().isBetterThan(placementResult5.damage())) {
                    if (flag5) {
                        placementResult2 = placementResult3;
                    } else {
                        placementResult = placementResult3;
                    }
                }
            }
        }

        CrystalPlacementUtil.PlacementResult placementResult6 = flag4
                && placementResult != null
                && placementResult2 != null
                && placementResult2.damage().targetDamage() > 1.1F * placementResult.damage().targetDamage()
            ? placementResult2
            : (placementResult != null ? placementResult : placementResult2);
        if (flag2 && !flag4 && flag3) {
            float f = placementResult6 == null ? 0.0F : 1.5F * placementResult6.damage().targetDamage();
            if (f > ExplosionDamageUtil.maxExplosionDamage(livingEntity)) {
                return placementResult6;
            }

            CrystalPlacementUtil.PlacementResult placementResult7 = findMinePlacement(livingEntity, flag, damageLimits, intSet, f);
            return placementResult7 != null ? placementResult7 : placementResult6;
        } else {
            return placementResult6;
        }
    }

    public static CrystalPlacementUtil.PlacementResult evaluateCrystalPlacement(
        BlockPos blockPos, LivingEntity livingEntity, boolean flag, CrystalPlacementUtil.DamageLimits damageLimits, IntSet intSet, int i
    ) {
        boolean flag2 = InventoryUtil.countItem(Items.OBSIDIAN) > 0;
        return evaluateCrystalPosition(blockPos, livingEntity, getPredictedOffset(livingEntity, i), flag2, flag, damageLimits, intSet);
    }

    private static CrystalPlacementUtil.PlacementResult evaluateCrystalPosition(
        BlockPos blockPos, LivingEntity livingEntity, Vec3 vec3d, boolean flag, boolean flag2, CrystalPlacementUtil.DamageLimits damageLimits, IntSet intSet
    ) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        boolean flag3;
        if (!blockState.is(Blocks.OBSIDIAN) && !blockState.is(Blocks.BEDROCK)) {
            flag3 = false;
            if (!flag || !canPlaceGlowstone(blockPos)) {
                return null;
            }
        } else {
            flag3 = true;
        }

        if (!isCrystalSpaceFree(blockPos, intSet)) {
            return null;
        }

        AABB box = getCrystalBox(blockPos);
        boolean flag4 = findVisibleBoxPoint(box, mc.player.entityInteractionRange()) != null;
        AABB box2 = livingEntity.getBoundingBox().move(vec3d);
        Vec3 vec3d2 = box2.getCenter();
        Vec3 vec3d3 = new Vec3(vec3d2.x, box2.maxY, vec3d2.z);
        if (!flag4) {
            return null;
        }

        if (!canExplosionReach(blockPos, flag3 ? vec3d3 : vec3d2)) {
            return null;
        }

        BlockHitResult blockHitResult = findTopFaceHit(blockPos, box);
        if (blockHitResult == null) {
            blockHitResult = flag3 ? getInteractHit(blockPos, flag2) : getPlaceHit(blockPos, flag2);
        }

        if (blockHitResult == null) {
            return null;
        } else {
            CrystalPlacementUtil.ExplosionDamage explosionDamage = calculateCrystalDamage(blockPos, livingEntity, vec3d);
            if (!isSafeForSelf(explosionDamage, livingEntity, damageLimits)) {
                return null;
            } else {
                return flag3
                    ? new CrystalPlacementUtil.PlacementResult(blockPos, blockHitResult, null, null, explosionDamage)
                    : new CrystalPlacementUtil.PlacementResult(blockPos, null, blockHitResult, null, explosionDamage);
            }
        }
    }

    private static boolean isCrystalSpaceFree(BlockPos blockPos, IntSet intSet) {
        if (!mc.level.isEmptyBlock(blockPos.above())) {
            return false;
        }

        AABB box = new AABB(blockPos.getX(), blockPos.getY() + 1, blockPos.getZ(), blockPos.getX() + 1, blockPos.getY() + 3, blockPos.getZ() + 1);
        return mc.level.getEntities((Entity)null, box, entity2 -> !intSet.contains(entity2.getId())).isEmpty();
    }

    private static boolean canExplosionReach(BlockPos blockPos, Vec3 vec3d) {
        Vec3 vec3d2 = Vec3.atCenterOf(blockPos).add(0.0, 0.5, 0.0);
        boolean flag = new AABB(blockPos).clip(vec3d2.add(0.0, 0.01, 0.0), vec3d).isPresent();
        return !flag && hasClearLine(vec3d2, vec3d);
    }

    private static CrystalPlacementUtil.ExplosionDamage calculateCrystalDamage(BlockPos blockPos, LivingEntity livingEntity, Vec3 vec3d) {
        return new CrystalPlacementUtil.ExplosionDamage(ExplosionDamageUtil.anchorDamage(blockPos, livingEntity, vec3d), ExplosionDamageUtil.anchorDamage(blockPos, mc.player));
    }

    private static CrystalPlacementUtil.PlacementResult findMinePlacement(
        LivingEntity livingEntity, boolean flag, CrystalPlacementUtil.DamageLimits damageLimits, IntSet intSet, float f
    ) {
        int i = findBestPickaxeSlot();
        if (i != -1 && mc.player.onGround()) {
            ItemStack itemStack = mc.player.getInventory().getItem(i);
            Vec3 vec3d = livingEntity.position();
            Vec3 vec3d2 = livingEntity.getBoundingBox().getCenter();
            BlockPos blockPos = livingEntity.blockPosition();
            CrystalPlacementUtil.PlacementResult placementResult = null;
            double d = 0.0;

            for (BlockPos blockPos2 : BlockPos.betweenClosed(blockPos.offset(-2, -2, -2), blockPos.offset(2, -1, 2))) {
                BlockPos blockPos3 = blockPos2.immutable();
                if (getBreakTicks(itemStack, blockPos3) <= 4 && isCrystalSpaceFree(blockPos3, intSet)) {
                    boolean flag2 = findVisibleBoxPoint(getCrystalBox(blockPos3), mc.player.entityInteractionRange()) != null;
                    if (flag2 && canExplosionReach(blockPos3, vec3d2)) {
                        CrystalPlacementUtil.ExplosionDamage explosionDamage = calculateCrystalDamage(blockPos3, livingEntity, Vec3.ZERO);
                        double d2 = explosionDamage.targetDamage() * (1.0 + 0.2 * Math.max(0.0, getFacingFactor(livingEntity, vec3d, blockPos3)));
                        if (explosionDamage.targetDamage() >= f && d2 > d && isSafeForSelf(explosionDamage, livingEntity, damageLimits)) {
                            BlockHitResult blockHitResult = getInteractHit(blockPos3, flag);
                            if (blockHitResult != null && canMineBlock(blockPos3)) {
                                placementResult = new CrystalPlacementUtil.PlacementResult(blockPos3, null, null, blockHitResult, explosionDamage);
                                d = d2;
                            }
                        }
                    }
                }
            }

            return placementResult;
        } else {
            return null;
        }
    }

    private static boolean canMineBlock(BlockPos blockPos) {
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView = new ExplosionDamageUtil.SimulatedBlockView(mc.level, blockPos, Blocks.AIR.defaultBlockState());
        Vec3 vec3d = mc.player.getEyePosition();
        double d = mc.player.blockInteractionRange();

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            Direction direction2 = direction.getOpposite();
            if (direction != Direction.UP && isSolidSupportFace(blockPos2, direction2)) {
                Vec3 vec3d2 = Vec3.atCenterOf(blockPos2).add(Vec3.atLowerCornerOf(direction2.getUnitVec3i()).scale(0.5));

                for (int i = -1; i <= 1; i++) {
                    for (int i2 = -1; i2 <= 1; i2++) {
                        Vec3 vec3d3 = switch (direction2.getAxis()) {
                            case X -> vec3d2.add(0.0, 0.35 * i, 0.35 * i2);
                            case Y -> vec3d2.add(0.35 * i, 0.0, 0.35 * i2);
                            case Z -> vec3d2.add(0.35 * i, 0.35 * i2, 0.0);
                        };
                        Vec3 vec3d4 = vec3d3.add(vec3d3.subtract(vec3d).normalize().scale(0.05));
                        BlockHitResult blockHitResult = simulatedBlockView.clip(new ClipContext(vec3d, vec3d4, Block.OUTLINE, Fluid.NONE, CollisionContext.empty()));
                        boolean flag = blockHitResult.getType() == Type.BLOCK
                            && blockHitResult.getBlockPos().equals(blockPos2)
                            && blockHitResult.getDirection() == direction2
                            && vec3d.distanceToSqr(blockHitResult.getLocation()) <= d * d;
                        if (flag) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public static int findBestPickaxeSlot() {
        BlockState blockState = Blocks.STONE.defaultBlockState();
        int i = -1;
        float f = 0.0F;
        int i2 = Math.min(36, mc.player.getInventory().getContainerSize());

        for (int i3 = 0; i3 < i2; i3++) {
            ItemStack itemStack = mc.player.getInventory().getItem(i3);
            if (itemStack.is(ItemTags.PICKAXES)) {
                float f2 = getMiningSpeed(itemStack, blockState);
                if (!(f2 <= f)) {
                    f = f2;
                    i = i3;
                }
            }
        }

        return i;
    }

    public static int getBreakTicks(ItemStack itemStack, BlockPos blockPos) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        float f = blockState.getDestroySpeed(mc.level, blockPos);
        boolean flag;
        if (f > 0.0F && !blockState.canBeReplaced() && !blockState.hasBlockEntity() && blockState.getFluidState().isEmpty()) {
            flag = !blockState.is(Blocks.OBSIDIAN);
        } else {
            flag = false;
        }

        boolean flag2 = mc.player.hasEffect(MobEffects.MINING_FATIGUE);
        if (flag && !flag2 && itemStack.isCorrectToolForDrops(blockState)) {
            float f2 = getMiningSpeed(itemStack, blockState) / f / 30.0F;
            return f2 >= 1.0F ? 0 : Mth.ceil(1.0F / f2);
        } else {
            return Integer.MAX_VALUE;
        }
    }

    private static float getMiningSpeed(ItemStack itemStack, BlockState blockState) {
        float f = itemStack.getDestroySpeed(blockState);
        int i = EnchantmentHelper.getItemEnchantmentLevel(mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), itemStack);
        if (f > 1.0F && i > 0) {
            f += i * i + 1;
        }

        if (MobEffectUtil.hasDigSpeed(mc.player)) {
            f *= 1.0F + (MobEffectUtil.getDigSpeedAmplification(mc.player) + 1) * 0.2F;
        }

        float f2 = f * (float)mc.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        if (mc.player.isEyeInFluid(FluidTags.WATER)) {
            f2 *= (float)mc.player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED);
        }

        return mc.player.onGround() ? f2 : f2 / 5.0F;
    }

    private static Vec3 getPredictedOffset(LivingEntity livingEntity, int i) {
        return i > 0 ? predictMotion(livingEntity, i) : Vec3.ZERO;
    }

    private static Vec3 predictMotion(LivingEntity livingEntity, int i) {
        Vec3 vec3d = new Vec3(livingEntity.getX() - livingEntity.xo, livingEntity.getY() - livingEntity.yo, livingEntity.getZ() - livingEntity.zo);
        boolean flag = livingEntity.isFallFlying() || livingEntity.onClimbable() || livingEntity.isInWater() || livingEntity.isPassenger() || vec3d.lengthSqr() > 9.0;
        if (flag) {
            return Vec3.ZERO;
        }

        List list = List.of();
        AABB box = livingEntity.getBoundingBox();
        Vec3 vec3d2 = Vec3.ZERO;

        for (int i2 = 0; i2 < i; i2++) {
            Vec3 vec3d3 = new Vec3(vec3d.x, (vec3d.y - 0.08) * 0.98, vec3d.z);
            Vec3 vec3d4 = Entity.collideBoundingBox(livingEntity, vec3d3, box.move(vec3d2), mc.level, list);
            vec3d2 = vec3d2.add(vec3d4);
            boolean flag2;
            double d;
            if (vec3d3.y < 0.0 && vec3d4.y != vec3d3.y) {
                flag2 = true;
                d = 1.0;
            } else {
                flag2 = false;
                d = 0.91;
            }

            double d2 = d;
            vec3d = new Vec3(vec3d4.x == vec3d3.x ? vec3d3.x * d2 : 0.0, flag2 ? 0.0 : vec3d3.y, vec3d4.z == vec3d3.z ? vec3d3.z * d2 : 0.0);
        }

        return vec3d2;
    }

    private static double getFacingFactor(LivingEntity livingEntity, Vec3 vec3d, BlockPos blockPos) {
        Vec3 vec3d2 = new Vec3(blockPos.getX() + 0.5 - vec3d.x, 0.0, blockPos.getZ() + 0.5 - vec3d.z);
        return vec3d2.lengthSqr() < 0.09 ? 0.0 : -Vec3.directionFromRotation(0.0F, livingEntity.getYRot()).dot(vec3d2.normalize());
    }

    private static int getAirDepthBelow(BlockPos blockPos) {
        int i = 0;

        while (i < 5 && mc.level.getBlockState(blockPos.below(i + 1)).canBeReplaced()) {
            i++;
        }

        return i;
    }

    public static CrystalPlacementUtil.PlacementResult findBestAnchorPlacement(
        LivingEntity livingEntity, BlockPos blockPos, Collection<BlockPos> blockPoses, boolean flag, boolean flag2, boolean flag3, CrystalPlacementUtil.DamageLimits damageLimits, int i
    ) {
        Vec3 vec3d = predictMotion(livingEntity, i);
        Vec3 vec3d2 = livingEntity.position().add(vec3d);
        AABB box = livingEntity.getBoundingBox().move(vec3d);
        BlockPos blockPos2 = BlockPos.containing(vec3d2);
        int i2 = 1 + getAirDepthBelow(blockPos2);
        double d = livingEntity.onGround() ? 0.3 : 0.0;
        float f = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
        CrystalPlacementUtil.PlacementResult placementResult = null;
        int i3 = Integer.MAX_VALUE;
        boolean flag4 = false;
        double d2 = 0.0;

        for (BlockPos blockPos3 : BlockPos.betweenClosed(blockPos2.offset(-5, -i2, -5), blockPos2.offset(5, 1, 5))) {
            BlockPos blockPos4 = blockPos3.immutable();
            if (!blockPos4.equals(blockPos) && !blockPoses.contains(blockPos4)) {
                boolean flag5 = mc.level.getBlockState(blockPos4).is(Blocks.RESPAWN_ANCHOR);
                boolean flag6 = Math.abs(blockPos4.getX() - blockPos2.getX()) > 3 || Math.abs(blockPos4.getZ() - blockPos2.getZ()) > 3;
                if (flag5 || !flag6) {
                    CrystalPlacementUtil.PlacementResult placementResult2 = evaluateAnchorPosition(blockPos4, livingEntity, vec3d, null, flag, flag2, flag3, damageLimits);
                    if (placementResult2 != null) {
                        Vec3 vec3d3 = Vec3.atCenterOf(blockPos4);
                        int i4 = (int)vec3d3.distanceTo(CombatUtil.clampToBox(vec3d3, box));
                        float f2 = placementResult2.damage().targetDamage();
                        boolean flag7 = f2 >= f;
                        double d3 = Math.max(0.0, getFacingFactor(livingEntity, vec3d2, blockPos4));
                        double d4 = f2 * (1.0 + d * d3) - placementResult2.damage().selfDamage();
                        boolean flag8;
                        if (placementResult == null) {
                            flag8 = true;
                        } else if (flag7 != flag4) {
                            flag8 = flag7;
                        } else if (i4 != i3) {
                            flag8 = i4 < i3;
                        } else {
                            flag8 = d4 > d2 || d4 == d2 && placementResult2.supportHit() == null && placementResult.supportHit() != null;
                        }

                        if (flag8) {
                            placementResult = placementResult2;
                            i3 = i4;
                            flag4 = flag7;
                            d2 = d4;
                        }
                    }
                }
            }
        }

        return placementResult;
    }

    public static CrystalPlacementUtil.PlacementResult evaluateAnchorPosition(
        BlockPos blockPos, LivingEntity livingEntity, Vec3 vec3d, BlockPos blockPos2, boolean flag, boolean flag2, boolean flag3, CrystalPlacementUtil.DamageLimits damageLimits
    ) {
        boolean flag4 = mc.level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, blockPos);
        Vec3 vec3d2 = mc.player.getEyePosition();
        if (vec3d2.distanceTo(CombatUtil.clampToBox(vec3d2, new AABB(blockPos))) > mc.player.blockInteractionRange()) {
            return null;
        }

        if (!flag4) {
            BlockState blockState = mc.level.getBlockState(blockPos);
            boolean flag5 = blockState.is(Blocks.RESPAWN_ANCHOR);
            if (!flag5) {
                if (InventoryUtil.countItem(Items.RESPAWN_ANCHOR) == 0) {
                    return null;
                }

                if (!canPlaceAnchor(blockPos)) {
                    return null;
                }
            }

            boolean flag6 = !flag5 || blockState.getValue(RespawnAnchorBlock.CHARGE) == 0;
            if (flag6 && InventoryUtil.countItem(Items.GLOWSTONE) == 0) {
                return null;
            }

            if (!flag) {
                return null;
            }

            BlockHitResult blockHitResult;
            BlockHitResult blockHitResult2;
            label74: {
                blockHitResult = flag5 ? getInteractHit(blockPos, flag3) : null;
                boolean flag7;
                if (flag5) {
                    blockHitResult2 = null;
                    if (blockHitResult != null) {
                        break label74;
                    }

                    flag7 = true;
                } else if (isReplaceablePlant(blockState)) {
                    blockHitResult2 = getInteractHit(blockPos, flag3);
                    if (blockHitResult2 != null) {
                        break label74;
                    }

                    flag7 = true;
                } else {
                    blockHitResult2 = getPlaceHit(blockPos, flag3);
                    flag7 = blockHitResult2 == null;
                }

                boolean flag8 = flag7;
                if (flag8) {
                    return null;
                }
            }

            CrystalPlacementUtil.ExplosionDamage explosionDamage = new CrystalPlacementUtil.ExplosionDamage(
                ExplosionDamageUtil.crystalDamageAt(blockPos, livingEntity, vec3d), ExplosionDamageUtil.crystalDamageAt(blockPos, mc.player)
            );
            float f = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            boolean flag9 = blockPos.equals(blockPos2);
            boolean flag10 = flag2 || explosionDamage.selfDamage() < f - 0.5F && explosionDamage.selfDamage() <= damageLimits.maxSelfDamage();
            boolean flag11 = flag9 ? flag10 : explosionDamage.isSafe(f, livingEntity.getHealth() + livingEntity.getAbsorptionAmount(), damageLimits, flag2);
            return flag11 ? new CrystalPlacementUtil.PlacementResult(blockPos, blockHitResult, blockHitResult2, null, explosionDamage) : null;
        } else {
            return null;
        }
    }

    public static CrystalPlacementUtil.AnchorBlockPlacement findAnchorShieldPlacement(
        BlockPos blockPos, LivingEntity livingEntity, boolean flag, boolean flag2, CrystalPlacementUtil.DamageLimits damageLimits
    ) {
        if (InventoryUtil.countItem(Items.OBSIDIAN) == 0) {
            return null;
        }

        Vec3 vec3d = Vec3.atCenterOf(blockPos);
        Vec3 vec3d2 = mc.player.getEyePosition().subtract(vec3d).normalize();
        float f = ExplosionDamageUtil.crystalDamageAt(blockPos, mc.player);
        float f2 = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
        CrystalPlacementUtil.AnchorBlockPlacement anchorBlockPlacement = null;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            Vec3 vec3d3 = Vec3.atCenterOf(blockPos2).subtract(vec3d).normalize();
            if (!(vec3d3.dot(vec3d2) < 0.0) && canPlaceGlowstone(blockPos2) && canReachAnchorFace(blockPos, blockPos2, flag2)) {
                BlockHitResult blockHitResult = getPlaceHit(blockPos2, flag2);
                if (blockHitResult != null) {
                    CrystalPlacementUtil.ExplosionDamage explosionDamage = new CrystalPlacementUtil.ExplosionDamage(
                        ExplosionDamageUtil.crystalDamageWithReplacedBlocks(blockPos, blockPos2, livingEntity),
                        ExplosionDamageUtil.crystalDamageWithReplacedBlocks(blockPos, blockPos2, mc.player)
                    );
                    boolean flag3 = explosionDamage.selfDamage() < f;
                    if (flag3 && isSafeDamage(explosionDamage, livingEntity, damageLimits, flag) && (anchorBlockPlacement == null || explosionDamage.isBetterForAnchor(anchorBlockPlacement.damage(), f2))) {
                        anchorBlockPlacement = new CrystalPlacementUtil.AnchorBlockPlacement(blockPos2, blockHitResult, explosionDamage);
                    }
                }
            }
        }

        return anchorBlockPlacement;
    }

    public static int countShieldableSides(BlockPos blockPos, int i) {
        if (i > 0 && InventoryUtil.countItem(Items.OBSIDIAN) != 0) {
            Vec3 vec3d = mc.player.getEyePosition().subtract(Vec3.atCenterOf(blockPos)).normalize();
            int i2 = 0;

            for (Direction direction : Direction.values()) {
                boolean flag = direction.getUnitVec3().dot(vec3d) >= 0.0;
                if (flag && canPlaceGlowstone(blockPos.relative(direction))) {
                    if (++i2 == i) {
                        return i2;
                    }
                }
            }

            return i2;
        } else {
            return 0;
        }
    }

    public static CrystalPlacementUtil.BlockingPlacement findSelfProtectPlacement(
        LivingEntity livingEntity, Iterable<BlockPos> blockPoses, Collection<BlockPos> blockPoses2, BlockPos blockPos, IntSet intSet, Object2IntMap<BlockPos> object2IntMap, boolean flag
    ) {
        if (InventoryUtil.countItem(Items.OBSIDIAN) == 0) {
            return null;
        }

        Vec3 vec3d = null;
        BlockPos blockPos2 = null;
        float f = 0.0F;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal endCrystalEntity && endCrystalEntity.isAlive() && !endCrystalEntity.blockPosition().equals(blockPos) && !intSet.contains(endCrystalEntity.getId())) {
                Vec3 vec3d2 = endCrystalEntity.position();
                float f2 = ExplosionDamageUtil.crystalDamage(vec3d2, mc.player);
                if (!(f2 <= f)
                    && !(f2 <= ExplosionDamageUtil.crystalDamage(vec3d2, livingEntity))
                    && object2IntMap.getInt(endCrystalEntity.blockPosition()) < 2
                    && isEnemyNear(vec3d2, 6.0)) {
                    vec3d = vec3d2;
                    blockPos2 = null;
                    f = f2;
                }
            }
        }

        for (BlockPos blockPos3 : blockPoses) {
            boolean flag2 = mc.level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, blockPos3);
            if (!flag2 && !blockPoses2.contains(blockPos3)) {
                float f3 = ExplosionDamageUtil.crystalDamageAt(blockPos3, mc.player);
                if (!(f3 <= f)
                    && !(f3 <= ExplosionDamageUtil.crystalDamageAt(blockPos3, livingEntity))
                    && object2IntMap.getInt(blockPos3) < 2
                    && isEnemyNear(Vec3.atCenterOf(blockPos3), 7.0)) {
                    vec3d = Vec3.atCenterOf(blockPos3);
                    blockPos2 = blockPos3;
                    f = f3;
                }
            }
        }

        if (vec3d == null) {
            return null;
        } else {
            Vec3 vec3d3 = vec3d;
            BlockPos blockPos4 = blockPos2;
            ToDoubleFunction<BlockPos> toDoubleFunction = blockPos4 == null
                ? blockPos5 -> ExplosionDamageUtil.crystalDamageWithBlock(vec3d3, blockPos5, mc.player)
                : blockPos6 -> ExplosionDamageUtil.crystalDamageWithReplacedBlocks(blockPos4, blockPos6, mc.player);
            if (blockPos2 == null) {
                BlockPos blockPos7 = BlockPos.containing(vec3d);
                return findBlockingPlacement(vec3d, blockPos7, f, toDoubleFunction, flag);
            } else {
                BlockPos blockPos8 = blockPos2;
                return findBlockingPlacement(vec3d, blockPos8, f, toDoubleFunction, flag);
            }
        }
    }

    private static boolean isEnemyNear(Vec3 vec3d, double d) {
        for (Player playerEntity : mc.level.players()) {
            if (isEnemyPlayer(playerEntity) && playerEntity.getEyePosition().distanceToSqr(vec3d) <= d * d) {
                return true;
            }
        }

        return false;
    }

    private static CrystalPlacementUtil.BlockingPlacement findBlockingPlacement(
        Vec3 vec3d, BlockPos blockPos, float f, ToDoubleFunction<BlockPos> toDoubleFunction, boolean flag
    ) {
        AABB box = mc.player.getBoundingBox();
        Vec3 vec3d2 = mc.player.getEyePosition();
        Vec3 vec3d3 = box.getCenter();
        Vec3 vec3d4 = new Vec3(vec3d3.x, box.minY + 0.1, vec3d3.z);
        double d = mc.player.blockInteractionRange();
        AABB box2 = new AABB(vec3d, vec3d2).minmax(box).inflate(1.0);
        float f2 = f - 1.0F;
        CrystalPlacementUtil.BlockingPlacement blockingPlacement = null;

        for (BlockPos blockPos2 : BlockPos.betweenClosed(BlockPos.containing(box2.minX, box2.minY, box2.minZ), BlockPos.containing(box2.maxX, box2.maxY, box2.maxZ))) {
            AABB box3 = new AABB(blockPos2);
            if (vec3d2.distanceToSqr(CombatUtil.clampToBox(vec3d2, box3)) <= d * d) {
                boolean flag2;
                if (!box3.clip(vec3d, vec3d2).isPresent() && !box3.clip(vec3d, vec3d3).isPresent()) {
                    flag2 = box3.clip(vec3d, vec3d4).isPresent();
                } else {
                    flag2 = true;
                }

                BlockPos blockPos3 = blockPos2.immutable();
                if (flag2 && canPlaceGlowstone(blockPos3)) {
                    float f3 = (float)toDoubleFunction.applyAsDouble(blockPos3);
                    if (!(f3 > f2)) {
                        BlockHitResult blockHitResult = getPlaceHit(blockPos3, flag);
                        if (blockHitResult != null) {
                            f2 = f3;
                            blockingPlacement = new CrystalPlacementUtil.BlockingPlacement(blockPos, blockPos3, blockHitResult);
                        }
                    }
                }
            }
        }

        return blockingPlacement;
    }

    public static BlockHitResult findTopFaceHit(BlockPos blockPos, AABB box) {
        Vec3 vec3d = mc.player.getEyePosition();
        double d = blockPos.getY() + 1.0;
        if (vec3d.y <= d) {
            return null;
        }

        Vec3 vec3d2 = RaycastUtil.getDirection(mc.player.getYRot(), mc.player.getXRot());
        BlockHitResult blockHitResult = null;
        if (vec3d2.y < 0.0) {
            Vec3 vec3d3 = vec3d.add(vec3d2.scale((d - vec3d.y) / vec3d2.y));
            boolean flag = vec3d3.x > blockPos.getX() && vec3d3.x < blockPos.getX() + 1.0 && vec3d3.z > blockPos.getZ() && vec3d3.z < blockPos.getZ() + 1.0;
            if (flag) {
                blockHitResult = raycastToPoint(blockPos, box, vec3d3);
            }

            if (blockHitResult != null) {
                return blockHitResult;
            }
        }

        double d2 = -2.0;

        for (int i = 0; i <= 2; i++) {
            for (int i2 = 0; i2 <= 2; i2++) {
                Vec3 vec3d4 = new Vec3(blockPos.getX() + 0.1 + 0.4 * i, blockPos.getY() + 1.0, blockPos.getZ() + 0.1 + 0.4 * i2);
                double d3 = vec3d2.dot(vec3d4.subtract(vec3d).normalize());
                if (!(d3 <= d2)) {
                    BlockHitResult blockHitResult2 = raycastToPoint(blockPos, box, vec3d4);
                    if (blockHitResult2 != null) {
                        blockHitResult = blockHitResult2;
                        d2 = d3;
                    }
                }
            }
        }

        return blockHitResult;
    }

    private static BlockHitResult raycastToPoint(BlockPos blockPos, AABB box, Vec3 vec3d) {
        Vec3 vec3d2 = mc.player.getEyePosition();
        if (getReachDistance(box, vec3d) > mc.player.entityInteractionRange()) {
            return null;
        } else {
            Vec2 vec2f = RotationUtil.getRotations(vec3d2, vec3d);
            HitResult hitResult = RaycastUtil.raycastBlocks(vec2f.x, vec2f.y, mc.player.blockInteractionRange(), false);
            if (hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == Type.BLOCK) {
                boolean flag = !mc.level.getBlockState(blockPos).canBeReplaced();
                boolean flag2 = flag ? blockHitResult.getBlockPos().equals(blockPos) && blockHitResult.getDirection() == Direction.UP : isPlacementHit(blockHitResult, blockPos);
                return flag2 ? blockHitResult : null;
            } else {
                return null;
            }
        }
    }

    private static double getReachDistance(AABB box, Vec3 vec3d) {
        Vec3 vec3d2 = mc.player.getEyePosition();
        return box.contains(vec3d2) ? 0.0 : box.clip(vec3d2, vec3d).map(vec3d2::distanceTo).orElse(Double.MAX_VALUE);
    }

    private static AABB getCrystalBox(BlockPos blockPos) {
        return net.minecraft.world.entity.EntityTypes.END_CRYSTAL.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(blockPos.above()));
    }

    public static Vec3 getAttackPoint(BlockPos blockPos, Vec3 vec3d) {
        AABB box = getCrystalBox(blockPos);
        double d = mc.player.entityInteractionRange();
        if (getReachDistance(box, vec3d) <= d) {
            return vec3d;
        }

        Vec3 vec3d2 = findVisibleBoxPoint(box, d);
        return vec3d2 != null ? vec3d2 : vec3d;
    }

    public static BlockHitResult getInteractHit(BlockPos blockPos, boolean flag) {
        BlockHitResult blockHitResult = raycastCurrentRotation(blockPos);
        return blockHitResult != null && blockHitResult.getBlockPos().equals(blockPos) ? blockHitResult : AimPointUtil.getBlockHit(blockPos, (float)mc.player.blockInteractionRange(), flag);
    }

    private static BlockHitResult raycastCurrentRotation(BlockPos blockPos) {
        float f = mc.player.getYRot();
        float f2 = mc.player.getXRot();
        double d = mc.player.blockInteractionRange();
        Vec3 vec3d = mc.player.getEyePosition();
        Vec3 vec3d2 = vec3d.add(RaycastUtil.getDirection(f, f2).scale(d));
        if (new AABB(blockPos).clip(vec3d, vec3d2).isEmpty()) {
            return null;
        }

        HitResult hitResult = RaycastUtil.raycastBlocks(f, f2, d, false);
        return hitResult instanceof BlockHitResult blockHitResult && hitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private static boolean isPlacementHit(BlockHitResult blockHitResult, BlockPos blockPos) {
        BlockPos blockPos2 = blockHitResult.getBlockPos();
        return blockPos2.equals(blockPos)
            ? mc.level.getBlockState(blockPos).canBeReplaced()
            : blockPos2.relative(blockHitResult.getDirection()).equals(blockPos) && isSolidSupportFace(blockPos2, blockHitResult.getDirection());
    }

    private static boolean isSolidSupportFace(BlockPos blockPos, Direction direction) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        return !blockState.canBeReplaced()
            && !blockState.hasBlockEntity()
            && !blockState.is(Blocks.CRAFTING_TABLE)
            && !blockState.is(Blocks.RESPAWN_ANCHOR)
            && net.minecraft.world.level.block.Block.isFaceFull(blockState.getShape(mc.level, blockPos), direction);
    }

    public static boolean isReplaceablePlant(BlockState blockState) {
        return blockState.is(Blocks.KELP) || blockState.is(Blocks.KELP_PLANT);
    }

    private static BlockHitResult getPlaceHit(BlockPos blockPos, boolean flag) {
        BlockHitResult blockHitResult = raycastCurrentRotation(blockPos);
        if (blockHitResult != null && isPlacementHit(blockHitResult, blockPos)) {
            return blockHitResult;
        }

        float f = (float)mc.player.blockInteractionRange();
        boolean flag2 = !mc.level.getBlockState(blockPos).getShape(mc.level, blockPos).isEmpty();
        BlockHitResult blockHitResult2 = flag2 ? AimPointUtil.getBlockHit(blockPos, f, flag) : null;
        if (blockHitResult2 != null) {
            return blockHitResult2;
        }

        Vec3 vec3d = mc.player.getEyePosition();
        BlockHitResult blockHitResult3 = null;
        double d = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            Direction direction2 = direction.getOpposite();
            if (isSolidSupportFace(blockPos2, direction2)) {
                BlockHitResult blockHitResult4 = AimPointUtil.getBlockHit(blockPos2, direction2, f, flag);
                if (blockHitResult4 != null) {
                    double d2 = vec3d.distanceToSqr(blockHitResult4.getLocation());
                    if (!(d2 >= d)) {
                        d = d2;
                        blockHitResult3 = blockHitResult4;
                    }
                }
            }
        }

        return blockHitResult3;
    }

    private static boolean canReachAnchorFace(BlockPos blockPos, BlockPos blockPos2, boolean flag) {
        float f = (float)mc.player.blockInteractionRange();
        return flag ? AimPointUtil.getBlockHit(blockPos, f, true) != null : AimPointUtil.getBlockHit(blockPos, f, new AABB(blockPos2)) != null;
    }

    private static boolean canPlaceGlowstone(BlockPos blockPos) {
        return canPlaceItem(blockPos, Items.OBSIDIAN) && mc.level.getFluidState(blockPos).isEmpty();
    }

    private static boolean canPlaceAnchor(BlockPos blockPos) {
        boolean flag = isReplaceablePlant(mc.level.getBlockState(blockPos))
            ? isPlacementUnobstructed(blockPos, Items.RESPAWN_ANCHOR)
            : canPlaceItem(blockPos, Items.RESPAWN_ANCHOR);
        if (!flag) {
            return false;
        }

        FluidState fluidState = mc.level.getFluidState(blockPos);
        return fluidState.isEmpty() || fluidState.is(FluidTags.WATER);
    }

    private static boolean canPlaceItem(BlockPos blockPos, Item item) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        boolean flag;
        if (!blockState.isAir()) {
            if (blockState.canBeReplaced()) {
                boolean flag2 = new BlockPlaceContext(
                        mc.level, mc.player, InteractionHand.MAIN_HAND, new ItemStack(item), new BlockHitResult(Vec3.atCenterOf(blockPos), Direction.UP, blockPos, false)
                    )
                    .replacingClickedOnBlock();
                return flag2 && isPlacementUnobstructed(blockPos, item);
            }

            flag = false;
        } else {
            flag = true;
        }

        boolean flag3 = flag;
        return flag3 && isPlacementUnobstructed(blockPos, item);
    }

    private static boolean isPlacementUnobstructed(BlockPos blockPos, Item item) {
        return mc.level.getWorldBorder().isWithinBounds(blockPos)
            && !mc.level.isOutsideBuildHeight(blockPos)
            && mc.level.isUnobstructed(net.minecraft.world.level.block.Block.byItem(item).defaultBlockState(), blockPos, CollisionContext.empty());
    }

    private static boolean isSafeDamage(CrystalPlacementUtil.ExplosionDamage explosionDamage, LivingEntity livingEntity, CrystalPlacementUtil.DamageLimits damageLimits, boolean flag) {
        return explosionDamage.isSafe(mc.player.getHealth() + mc.player.getAbsorptionAmount(), livingEntity.getHealth() + livingEntity.getAbsorptionAmount(), damageLimits, flag);
    }

    private static boolean isSafeForSelf(CrystalPlacementUtil.ExplosionDamage explosionDamage, LivingEntity livingEntity, CrystalPlacementUtil.DamageLimits damageLimits) {
        return explosionDamage.isSafe(getEffectiveHealth(), livingEntity.getHealth() + livingEntity.getAbsorptionAmount(), damageLimits, false);
    }

    private static float getEffectiveHealth() {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack itemStack = mc.player.getItemInHand(hand);
            boolean flag;
            if (itemStack.is(Items.TOTEM_OF_UNDYING)) {
                flag = !mc.player.getCooldowns().isOnCooldown(itemStack);
            } else {
                flag = false;
            }

            if (flag) {
                return Float.MAX_VALUE;
            }
        }

        return mc.player.getHealth() + mc.player.getAbsorptionAmount();
    }

    private static CrystalPlacementUtil.ExplosionDamage calculateExplosionDamage(Vec3 vec3d, LivingEntity livingEntity) {
        return new CrystalPlacementUtil.ExplosionDamage(getExplosionDamage(vec3d, livingEntity), getExplosionDamage(vec3d, mc.player));
    }

    public static float getExplosionDamage(Vec3 vec3d, LivingEntity livingEntity) {
        return livingEntity != null && mc.level != null ? ExplosionDamageUtil.crystalDamage(vec3d, livingEntity) : 0.0F;
    }

    private static boolean hasClearLine(Vec3 vec3d, Vec3 vec3d2) {
        HitResult hitResult = RaycastUtil.raycast(vec3d.add(0.0, 0.01, 0.0), vec3d2, Block.COLLIDER, Fluid.NONE, false);
        return hitResult.getType() != Type.BLOCK;
    }

    public static boolean hasTotemAvailable() {
        ItemStack itemStack = mc.player.getOffhandItem();
        boolean flag;
        if (itemStack.is(Items.TOTEM_OF_UNDYING)) {
            flag = !mc.player.getCooldowns().isOnCooldown(itemStack);
        } else {
            flag = false;
        }

        if (flag) {
            return true;
        }

        int i = InventoryUtil.findHotbarIndex(Items.TOTEM_OF_UNDYING);
        if (i == -1) {
            return false;
        }

        ItemStack itemStack2 = mc.player.getInventory().getItem(i);
        return !mc.player.getCooldowns().isOnCooldown(itemStack2);
    }

    public record AnchorBlockPlacement(BlockPos pos, BlockHitResult hit, CrystalPlacementUtil.ExplosionDamage damage) {
    }

    public record BlockingPlacement(BlockPos threat, BlockPos pos, BlockHitResult hit) {
    }

    public record CrystalAttack(EndCrystal crystal, Vec3 aimPoint, CrystalPlacementUtil.ExplosionDamage damage) {
    }

    public record DamageLimits(float minTargetDamage, float maxSelfDamage) {
    }

    public record ExplosionDamage(float targetDamage, float selfDamage) {
        public boolean isSafe(float f, float f2, CrystalPlacementUtil.DamageLimits damageLimits, boolean flag) {
            boolean flag2 = this.targetDamage >= f2;
            boolean flag3 = flag || this.selfDamage < f - 0.5F;
            boolean flag4;
            if (!flag && !(this.selfDamage < this.targetDamage)) {
                flag4 = flag2;
            } else {
                flag4 = true;
            }

            boolean flag5 = flag || this.selfDamage <= damageLimits.maxSelfDamage();
            return flag3 && flag5 && (this.targetDamage >= damageLimits.minTargetDamage() || flag2) && flag4;
        }

        public boolean isBetterThan(CrystalPlacementUtil.ExplosionDamage explosionDamage) {
            if (explosionDamage == null) {
                return true;
            }

            int i = Float.compare(this.targetDamage, explosionDamage.targetDamage);
            return i > 0 || i == 0 && this.selfDamage < explosionDamage.selfDamage;
        }

        public boolean isBetterForAnchor(CrystalPlacementUtil.ExplosionDamage explosionDamage, float f) {
            if (explosionDamage == null) {
                return true;
            }

            boolean flag = this.targetDamage >= f;
            boolean flag2 = explosionDamage.targetDamage >= f;
            if (flag != flag2) {
                return flag;
            }

            int i = Float.compare(this.targetDamage - this.selfDamage, explosionDamage.targetDamage - explosionDamage.selfDamage);
            return i != 0 ? i > 0 : this.isBetterThan(explosionDamage);
        }
    }

    public record PlacePosition(BlockPos pos, BlockHitResult hit) {
    }

    public record PlacementResult(
        BlockPos pos, BlockHitResult hit, BlockHitResult supportHit, BlockHitResult mineHit, CrystalPlacementUtil.ExplosionDamage damage
    ) {
    }
}
