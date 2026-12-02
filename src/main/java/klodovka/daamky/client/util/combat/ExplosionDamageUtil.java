package klodovka.daamky.client.util.combat;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class ExplosionDamageUtil {
    private ExplosionDamageUtil() {
    }

    public static float crystalDamage(Vec3 vec3d, LivingEntity livingEntity) {
        return computeDamage(vec3d, livingEntity, Vec3.ZERO, livingEntity.level(), 6.0F);
    }

    public static float anchorDamage(BlockPos blockPos, LivingEntity livingEntity) {
        return anchorDamage(blockPos, livingEntity, Vec3.ZERO);
    }

    public static float anchorDamage(BlockPos blockPos, LivingEntity livingEntity, Vec3 vec3d) {
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView = new ExplosionDamageUtil.SimulatedBlockView(livingEntity.level(), blockPos, Blocks.OBSIDIAN.defaultBlockState());
        return computeDamage(Vec3.atCenterOf(blockPos).add(0.0, 0.5, 0.0), livingEntity, vec3d, simulatedBlockView, 6.0F);
    }

    public static float crystalDamageWithBlock(Vec3 vec3d, BlockPos blockPos, LivingEntity livingEntity) {
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView = new ExplosionDamageUtil.SimulatedBlockView(livingEntity.level(), blockPos, Blocks.OBSIDIAN.defaultBlockState());
        return computeDamage(vec3d, livingEntity, Vec3.ZERO, simulatedBlockView, 6.0F);
    }

    public static float crystalDamageAt(BlockPos blockPos, LivingEntity livingEntity) {
        return crystalDamageAt(blockPos, livingEntity, Vec3.ZERO);
    }

    public static float crystalDamageAt(BlockPos blockPos, LivingEntity livingEntity, Vec3 vec3d) {
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView = new ExplosionDamageUtil.SimulatedBlockView(livingEntity.level(), blockPos, Blocks.AIR.defaultBlockState());
        return computeDamage(Vec3.atCenterOf(blockPos), livingEntity, vec3d, simulatedBlockView, 5.0F);
    }

    public static float crystalDamageWithReplacedBlocks(BlockPos blockPos, BlockPos blockPos2, LivingEntity livingEntity) {
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView = new ExplosionDamageUtil.SimulatedBlockView(livingEntity.level(), blockPos, Blocks.AIR.defaultBlockState());
        ExplosionDamageUtil.SimulatedBlockView simulatedBlockView2 = new ExplosionDamageUtil.SimulatedBlockView(simulatedBlockView, blockPos2, Blocks.OBSIDIAN.defaultBlockState());
        return computeDamage(Vec3.atCenterOf(blockPos), livingEntity, Vec3.ZERO, simulatedBlockView2, 5.0F);
    }

    public static float maxExplosionDamage(LivingEntity livingEntity) {
        return applyReductions(livingEntity, 1.0, 1.0, 6.0F);
    }

    private static float computeDamage(Vec3 vec3d, LivingEntity livingEntity, Vec3 vec3d2, BlockGetter blockView, float f) {
        if (!(livingEntity instanceof Player playerEntity && (playerEntity.isCreative() || playerEntity.isSpectator()))) {
            double d = livingEntity.position().add(vec3d2).distanceTo(vec3d);
            if (d > f * 2.0) {
                return 0.0F;
            }

            AABB box = livingEntity.getBoundingBox().move(vec3d2);
            return applyReductions(livingEntity, d, exposure(blockView, vec3d, box, CollisionContext.of(livingEntity)), f);
        } else {
            return 0.0F;
        }
    }

    private static float applyReductions(LivingEntity livingEntity, double d, double d2, float f) {
        if (!(livingEntity instanceof Player playerEntity && (playerEntity.isCreative() || playerEntity.isSpectator()))) {
            Difficulty difficulty = livingEntity instanceof Player ? livingEntity.level().getDifficulty() : Difficulty.NORMAL;
            float f2 = rawDamage(d, d2, f, difficulty);
            float f3 = livingEntity.getArmorValue();
            float f4 = (float)livingEntity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            float f5 = Mth.clamp(f3 - f2 / (2.0F + f4 / 4.0F), f3 * 0.2F, 20.0F);
            float f6 = f2 * (1.0F - f5 / 25.0F);
            MobEffectInstance statusEffectInstance = livingEntity.getEffect(MobEffects.RESISTANCE);
            if (statusEffectInstance != null) {
                f6 *= Math.max(0.0F, 1.0F - (statusEffectInstance.getAmplifier() + 1) * 0.2F);
            }

            return Math.max(0.0F, f6 * (1.0F - getProtectionLevel(livingEntity) / 25.0F));
        } else {
            return 0.0F;
        }
    }

    static float rawDamage(double d, double d2, float f, Difficulty difficulty) {
        if (d > f * 2.0) {
            return 0.0F;
        }

        double d3 = (1.0 - d / (f * 2.0)) * d2;
        float f2 = (float)((d3 * d3 + d3) * 7.0 * f + 1.0);
        switch (difficulty) {
            case PEACEFUL:
                return 0.0F;
            case EASY:
                return Math.min(f2 / 2.0F + 1.0F, f2);
            case NORMAL:
                return f2;
            case HARD:
                return f2 * 1.5F;
            default:
                throw new MatchException(null, null);
        }
    }

    static double exposure(BlockGetter blockView, Vec3 vec3d, AABB box, CollisionContext shapeContext) {
        double d = 1.0 / (box.getXsize() * 2.0 + 1.0);
        double d2 = 1.0 / (box.getYsize() * 2.0 + 1.0);
        double d3 = 1.0 / (box.getZsize() * 2.0 + 1.0);
        double d4 = (1.0 - Math.floor(1.0 / d) * d) / 2.0;
        double d5 = (1.0 - Math.floor(1.0 / d3) * d3) / 2.0;
        int i = 0;
        int i2 = 0;

        for (double d6 = 0.0; d6 <= 1.0; d6 += d) {
            for (double d7 = 0.0; d7 <= 1.0; d7 += d2) {
                for (double d8 = 0.0; d8 <= 1.0; d8 += d3) {
                    Vec3 vec3d2 = new Vec3(
                        Mth.lerp(d6, box.minX, box.maxX) + d4,
                        Mth.lerp(d7, box.minY, box.maxY),
                        Mth.lerp(d8, box.minZ, box.maxZ) + d5
                    );
                    BlockHitResult blockHitResult = blockView.clip(new ClipContext(vec3d2, vec3d, Block.COLLIDER, Fluid.NONE, shapeContext));
                    if (blockHitResult.getType() == Type.MISS) {
                        i2++;
                    }

                    i++;
                }
            }
        }

        return i == 0 ? 0.0 : (double)i2 / i;
    }

    private static int getProtectionLevel(LivingEntity livingEntity) {
        Registry registry = livingEntity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Optional optional = registry.get(Enchantments.PROTECTION);
        Optional optional2 = registry.get(Enchantments.BLAST_PROTECTION);
        int i = 0;

        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            if (equipmentSlot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR) {
                ItemStack itemStack = livingEntity.getItemBySlot(equipmentSlot);
                if (!itemStack.isEmpty()) {
                    if (optional.isPresent()) {
                        i += EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>)optional.get(), itemStack);
                    }

                    if (optional2.isPresent()) {
                        i += EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>)optional2.get(), itemStack) * 2;
                    }
                }
            }
        }

        return Mth.clamp(i, 0, 20);
    }

    record SimulatedBlockView(BlockGetter world, BlockPos position, BlockState replacement) implements BlockGetter {
        @Override
        public BlockState getBlockState(BlockPos blockPos) {
            return this.position.equals(blockPos) ? this.replacement : this.world.getBlockState(blockPos);
        }

        @Override
        public FluidState getFluidState(BlockPos blockPos) {
            return this.getBlockState(blockPos).getFluidState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos blockPos) {
            return this.position.equals(blockPos) ? null : this.world.getBlockEntity(blockPos);
        }

        @Override
        public int getHeight() {
            return this.world.getHeight();
        }

        @Override
        public int getMinY() {
            return this.world.getMinY();
        }
    }
}
