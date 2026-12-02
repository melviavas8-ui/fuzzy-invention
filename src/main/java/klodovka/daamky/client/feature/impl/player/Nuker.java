package klodovka.daamky.client.feature.impl.player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PreRotationEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.FeatureManager;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.RotationComponent;
import klodovka.daamky.client.setting.BooleanSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.TextSetting;
import klodovka.daamky.client.util.math.Rotation;
import klodovka.daamky.client.util.rotation.RotationUtil;
import net.minecraft.world.item.component.SwingAnimation;

@FeatureInfo(
    name = "Nuker",
    description = "feature.impl.player.nuker",
    displayName = "feature.impl.player.nuker",
    category = Category.PLAYER,
    subcategory = Subcategory.INTERACT
)
public final class Nuker extends Feature {
    private static final double[][] HIT_OFFSETS = new double[][]{
        {0.5, 0.5, 0.5}, {0.5, 0.9, 0.5}, {0.5, 0.1, 0.5}, {0.9, 0.5, 0.5}, {0.1, 0.5, 0.5}, {0.5, 0.5, 0.9}, {0.5, 0.5, 0.1}
    };
    private final NumberSetting distance = new NumberSetting("nuker.distance", 4.0F, 1.0F, 6.0F, 0.5F);
    private final BooleanSetting skipHidden = new BooleanSetting("nuker.skipHidden", true);
    private final BooleanSetting rotate = new BooleanSetting("nuker.rotate", false);
    private final BooleanSetting whitelist = new BooleanSetting("nuker.whitelist", false);
    private final TextSetting whiteBlocks = new TextSetting("nuker.whiteBlocks", "").setVisibleWhen(() -> false);
    private final TextSetting blackBlocks = new TextSetting("nuker.blackBlocks", "").setVisibleWhen(() -> false);
    private BlockPos currentTarget;
    private int searchCooldown;

    public static Nuker getInstance() {
        FeatureManager featureManager = Daamky.getInstance().getFeatureManager();
        return featureManager == null ? null : featureManager.getFeature(Nuker.class);
    }

    public boolean isBreaking() {
        return this.isEnabled() && this.currentTarget != null;
    }

    public BlockPos getBreakingPos() {
        return this.isBreaking() ? this.currentTarget : null;
    }

    public List<String> getBlockList(Nuker.BlockListType blockListType) {
        String string = this.getListSetting(blockListType).getValue();
        ArrayList arrayList = new ArrayList();
        if (string != null && !string.isBlank()) {
            for (String string2 : string.split(",")) {
                if (!string2.isBlank()) {
                    arrayList.add(string2.trim());
                }
            }
        }

        return arrayList;
    }

    public boolean addBlock(Nuker.BlockListType blockListType, String string) {
        List list = this.getBlockList(blockListType);
        if (list.contains(string)) {
            return false;
        }

        list.add(string);
        this.getListSetting(blockListType).setValue(String.join(",", list));
        return true;
    }

    public boolean removeBlock(Nuker.BlockListType blockListType, String string) {
        List list = this.getBlockList(blockListType);
        if (!list.remove(string)) {
            return false;
        }

        this.getListSetting(blockListType).setValue(String.join(",", list));
        return true;
    }

    public void clearBlocks(Nuker.BlockListType blockListType) {
        this.getListSetting(blockListType).setValue("");
    }

    private TextSetting getListSetting(Nuker.BlockListType blockListType) {
        return blockListType == Nuker.BlockListType.WHITE ? this.whiteBlocks : this.blackBlocks;
    }

    @Override
    public void onDisable() {
        this.currentTarget = null;
        this.searchCooldown = 0;
        super.onDisable();
    }

    @Override
    public void onEnable() {
        this.resetBreaking();
        super.onEnable();
    }

    @EventHandler
    public void onRotationUpdate(PreRotationEvent preRotationEvent) {
        if (this.rotate.getValue() && this.currentTarget != null && mc.player != null && mc.gui.screen() == null) {
            Vec3 vec3d = mc.player.getEyePosition();
            Vec3 vec3d2 = Vec3.atCenterOf(this.currentTarget).add(Vec3.atLowerCornerOf(this.getHitSide(vec3d, this.currentTarget).getUnitVec3i()).scale(0.5));
            float[] floats = RotationUtil.getRotationArray(vec3d, vec3d2);
            RotationComponent.rotateTo(new Rotation(floats[0], Mth.clamp(floats[1], -90.0F, 90.0F)), 180.0F, 90.0F, 2, 10);
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            this.currentTarget = null;
        } else if (mc.gui.screen() != null) {
            this.resetBreaking();
        } else {
            Vec3 vec3d = mc.player.getEyePosition();
            double d = this.distance.getValue().floatValue();
            if (this.currentTarget != null) {
                if (mc.level.getBlockState(this.currentTarget).isAir()) {
                    this.currentTarget = null;
                } else {
                    if (this.isInRange(vec3d, this.currentTarget, d) && this.isBreakable(this.currentTarget)) {
                        mc.gameMode.continueDestroyBlock(this.currentTarget, this.getHitSide(vec3d, this.currentTarget));
                        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        return;
                    }

                    this.resetBreaking();
                }
            }

            if (this.searchCooldown > 0) {
                this.searchCooldown--;
            } else {
                BlockPos blockPos = this.findTarget(vec3d, d);
                if (blockPos == null) {
                    this.searchCooldown = 3;
                } else {
                    this.currentTarget = blockPos;
                    if (!this.rotate.getValue()) {
                        mc.gameMode.startDestroyBlock(blockPos, this.getHitSide(vec3d, blockPos));
                        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        if (mc.level.getBlockState(blockPos).isAir()) {
                            this.currentTarget = null;
                        }
                    }
                }
            }
        }
    }

    private BlockPos findTarget(Vec3 vec3d, double d) {
        AABB box = mc.player.getBoundingBox().inflate(d);
        BlockPos blockPos = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos blockPos2 = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        AutoTool autoTool = AutoTool.getInstance();
        boolean flag;
        if (autoTool != null) {
            flag = autoTool.isEnabled();
        } else {
            flag = false;
        }

        HashSet hashSet = new HashSet<>(this.getBlockList(Nuker.BlockListType.WHITE));
        HashSet hashSet2 = new HashSet<>(this.getBlockList(Nuker.BlockListType.BLACK));
        boolean flag2;
        if (this.whitelist.getValue()) {
            flag2 = !hashSet.isEmpty();
        } else {
            flag2 = false;
        }

        ArrayList<Nuker.BlockCandidate> blockCandidates = new ArrayList<>();

        for (BlockPos blockPos3 : BlockPos.betweenClosed(blockPos, blockPos2)) {
            if (this.isInRange(vec3d, blockPos3, d) && this.isBreakable(blockPos3)) {
                String string = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(blockPos3).getBlock()).toString();
                if (!hashSet2.contains(string) && (!flag2 || hashSet.contains(string))) {
                    BlockPos blockPos4 = blockPos3.immutable();
                    blockCandidates.add(new Nuker.BlockCandidate(blockPos4, this.getBreakSpeed(blockPos4, flag ? autoTool : null), vec3d.distanceToSqr(Vec3.atCenterOf(blockPos4))));
                }
            }
        }

        blockCandidates.sort(Comparator.comparingDouble(Nuker.BlockCandidate::speed).reversed().thenComparingDouble(Nuker.BlockCandidate::distance));
        long l = System.nanoTime();

        for (Nuker.BlockCandidate blockCandidate : blockCandidates) {
            if (!this.skipHidden.getValue() || this.isVisible(vec3d, blockCandidate.pos())) {
                return blockCandidate.pos();
            }

            if (System.nanoTime() - l > 60000000L) {
                break;
            }
        }

        return null;
    }

    private float getBreakSpeed(BlockPos blockPos, AutoTool autoTool) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        float f = blockState.getDestroySpeed(mc.level, blockPos);
        if (f == 0.0F) {
            return Float.MAX_VALUE;
        } else {
            return autoTool != null ? autoTool.getBestBreakSpeed(blockState) / f : blockState.getDestroyProgress(mc.player, mc.level, blockPos);
        }
    }

    private boolean isBreakable(BlockPos blockPos) {
        BlockState blockState = mc.level.getBlockState(blockPos);
        return blockPos.getY() < mc.player.getBlockY()
            ? false
            : !blockState.isAir() && !(blockState.getBlock() instanceof LiquidBlock) && blockState.getDestroySpeed(mc.level, blockPos) >= 0.0F;
    }

    private boolean isInRange(Vec3 vec3d, BlockPos blockPos, double d) {
        double d2 = Mth.clamp(vec3d.x, blockPos.getX(), blockPos.getX() + 1.0);
        double d3 = Mth.clamp(vec3d.y, blockPos.getY(), blockPos.getY() + 1.0);
        double d4 = Mth.clamp(vec3d.z, blockPos.getZ(), blockPos.getZ() + 1.0);
        return vec3d.distanceToSqr(d2, d3, d4) <= d * d;
    }

    private boolean isVisible(Vec3 vec3d, BlockPos blockPos) {
        for (double[] doubles : HIT_OFFSETS) {
            Vec3 vec3d2 = new Vec3(blockPos.getX() + doubles[0], blockPos.getY() + doubles[1], blockPos.getZ() + doubles[2]);
            BlockHitResult blockHitResult = mc.level.clip(new ClipContext(vec3d, vec3d2, Block.COLLIDER, Fluid.NONE, mc.player));
            if (blockHitResult.getType() == Type.MISS || blockHitResult.getBlockPos().equals(blockPos)) {
                return true;
            }
        }

        return false;
    }

    private Direction getHitSide(Vec3 vec3d, BlockPos blockPos) {
        return Direction.getApproximateNearest(vec3d.subtract(Vec3.atCenterOf(blockPos)));
    }

    private void resetBreaking() {
        if (this.currentTarget != null) {
            if (mc.gameMode != null) {
                mc.gameMode.stopDestroyBlock();
            }

            this.currentTarget = null;
        }
    }

    record BlockCandidate(BlockPos pos, float speed, double distance) {
    }

    public enum BlockListType {
        WHITE,
        BLACK;
    }
}
