package klodovka.daamky.client.feature.impl.misc.autobuild;

import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

public final class BuildBlockUtil {
    private static final Set<Block> IGNORED_BLOCKS = Set.of(
        Blocks.NETHER_PORTAL,
        Blocks.END_PORTAL,
        Blocks.END_GATEWAY,
        Blocks.MOVING_PISTON,
        Blocks.PISTON_HEAD,
        Blocks.BUBBLE_COLUMN,
        Blocks.FROSTED_ICE,
        Blocks.BAMBOO,
        Blocks.KELP,
        Blocks.SEAGRASS,
        Blocks.VINE,
        Blocks.LILY_PAD,
        Blocks.FROGSPAWN,
        Blocks.FARMLAND,
        Blocks.DIRT_PATH
    );
    private static final List<Property<?>> DIRECTIONAL_PROPERTIES = List.of(
        BlockStateProperties.FACING,
        BlockStateProperties.HORIZONTAL_FACING,
        BlockStateProperties.FACING_HOPPER,
        BlockStateProperties.ROTATION_16,
        BlockStateProperties.HALF,
        BlockStateProperties.ATTACH_FACE,
        BlockStateProperties.ORIENTATION,
        BlockStateProperties.DOOR_HINGE,
        BlockStateProperties.BED_PART,
        BlockStateProperties.VERTICAL_DIRECTION
    );

    public static Item getItem(BlockState blockState) {
        Item item = blockState.getBlock().asItem();
        ClientLevel clientWorld = Minecraft.getInstance().level;
        return item == Items.AIR && clientWorld != null ? blockState.getCloneItemStack(clientWorld, BlockPos.ZERO, false).getItem() : item;
    }

    public static boolean isPlaceable(BlockState blockState) {
        Block block = blockState.getBlock();
        if (!blockState.isAir() && !(block instanceof LiquidBlock) && !(block instanceof BaseFireBlock) && !IGNORED_BLOCKS.contains(block)) {
            boolean flag = blockState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && blockState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
            if (blockState.hasProperty(BlockStateProperties.BED_PART) && blockState.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
                return false;
            }

            if (!flag) {
                Item item = block.asItem();
                if (item instanceof BlockItem && ((BlockItem)item).getBlock() == block) {
                    return true;
                }

                return false;
            }
        }

        return false;
    }

    public static boolean isDirectional(BlockState blockState) {
        boolean flag = blockState.hasProperty(BlockStateProperties.SLAB_TYPE) && blockState.getValue(BlockStateProperties.SLAB_TYPE) != SlabType.BOTTOM;
        if (flag) {
            return true;
        }

        for (Property property : DIRECTIONAL_PROPERTIES) {
            if (blockState.hasProperty(property)) {
                return true;
            }
        }

        return false;
    }

    public static BuildBlockUtil.BlockKind getKind(BlockState blockState) {
        return BuildBlockUtil.KindCache.KINDS[Block.getId(blockState)];
    }

    static BuildBlockUtil.BlockKind classify(BlockState blockState) {
        if (blockState == null || blockState.isAir()) {
            return BuildBlockUtil.BlockKind.AIR;
        }

        if (!isPlaceable(blockState)) {
            return BuildBlockUtil.BlockKind.MANUAL;
        }

        if (isDirectional(blockState)) {
            return BuildBlockUtil.BlockKind.DIRECTIONAL;
        }

        boolean flag;
        if (!blockState.hasProperty(BlockStateProperties.AXIS)) {
            flag = blockState.hasProperty(BlockStateProperties.HORIZONTAL_AXIS);
        } else {
            flag = true;
        }

        return flag ? BuildBlockUtil.BlockKind.AXIS : BuildBlockUtil.BlockKind.BLOCK;
    }

    private BuildBlockUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public enum BlockKind {
        AIR,
        BLOCK,
        AXIS,
        DIRECTIONAL,
        MANUAL;
    }

    static final class KindCache {
        static final BuildBlockUtil.BlockKind[] KINDS = buildKinds();

        private KindCache() {
        }

        private static BuildBlockUtil.BlockKind[] buildKinds() {
            int i = Block.BLOCK_STATE_REGISTRY.size();
            BuildBlockUtil.BlockKind[] blockKinds = new BuildBlockUtil.BlockKind[i];

            for (int i2 = 0; i2 < i; i2++) {
                blockKinds[i2] = BuildBlockUtil.classify(Block.BLOCK_STATE_REGISTRY.byId(i2));
            }

            return blockKinds;
        }
    }
}
