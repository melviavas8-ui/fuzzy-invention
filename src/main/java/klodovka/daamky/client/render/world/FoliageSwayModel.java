package klodovka.daamky.client.render.world;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier.AfterBakeBlock.Context;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class FoliageSwayModel extends WrapperBlockStateModel {
    private final FoliageSwayModel.FoliageType foliageType;
    private final QuadTransform swayTransform = this::applySway;

    private FoliageSwayModel(BlockStateModel blockStateModel, FoliageSwayModel.FoliageType foliageType2) {
        super(blockStateModel);
        this.foliageType = foliageType2;
    }

    public static BlockStateModel wrap(BlockStateModel blockStateModel, Context context) {
        FoliageSwayModel.FoliageType foliageType2 = FoliageSwayModel.FoliageType.fromState(context.state());
        return foliageType2 == FoliageSwayModel.FoliageType.NONE ? blockStateModel : new FoliageSwayModel(blockStateModel, foliageType2);
    }

    @Override
    public void emitQuads(QuadEmitter quadEmitter, BlockAndTintGetter blockRenderView, BlockPos blockPos, BlockState blockState, RandomSource random, Predicate<Direction> predicate) {
        quadEmitter.pushTransform(this.swayTransform);

        try {
            this.wrapped.emitQuads(quadEmitter, blockRenderView, blockPos, blockState, random, predicate);
        } finally {
            quadEmitter.popTransform();
        }
    }

    private boolean applySway(MutableQuadView mutableQuadView) {
        if (this.foliageType.isPlant() && Math.abs(mutableQuadView.faceNormal().y()) > 0.9F) {
            return true;
        }

        for (int i = 0; i < 4; i++) {
            int i2 = mutableQuadView.color(i);
            if (i2 >>> 24 == 255) {
                mutableQuadView.color(i, i2 & 16777215 | 255 - this.foliageType.getSwayWeight(mutableQuadView.y(i)) << 24);
            }
        }

        return true;
    }

    enum FoliageType {
        NONE,
        PLANT,
        LOWER_HALF,
        UPPER_HALF,
        LEAVES,
        VINE;

        int getSwayWeight(float f) {
            float f2 = Mth.clamp(f, 0.0F, 1.0F);
            switch (this) {
                case NONE:
                    return 0;
                case PLANT:
                    return 1 + Math.round(f2 * 10.0F);
                case LOWER_HALF:
                    return 1 + Math.round(f2 * 5.0F);
                case UPPER_HALF:
                    return 6 + Math.round(f2 * 5.0F);
                case LEAVES:
                    return 13;
                case VINE:
                    return 14;
                default:
                    throw new MatchException(null, null);
            }
        }

        boolean isPlant() {
            return this == PLANT || this == LOWER_HALF || this == UPPER_HALF;
        }

        static FoliageSwayModel.FoliageType fromState(BlockState blockState) {
            if (!blockState.getFluidState().isEmpty()) {
                return NONE;
            }

            Block block = blockState.getBlock();
            if (block instanceof LeavesBlock) {
                return LEAVES;
            }

            if (block instanceof VineBlock) {
                return VINE;
            }

            if (block instanceof DoublePlantBlock) {
                return blockState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? LOWER_HALF : UPPER_HALF;
            }

            boolean flag;
            if (!(block instanceof LilyPadBlock)
                && !(block instanceof FlowerBedBlock)
                && !(block instanceof LeafLitterBlock)
                && !(block instanceof MushroomBlock)
                && !(block instanceof AzaleaBlock)) {
                flag = block instanceof SeaPickleBlock;
            } else {
                flag = true;
            }

            return block instanceof VegetationBlock && !flag ? PLANT : NONE;
        }
    }
}
