package klodovka.daamky.api.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(Block.class)
public abstract class RemovalsBlockCullingMixin {
    @WrapOperation(
        method = "shouldRenderFace",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFaceOcclusionShape(Lnet/minecraft/core/Direction;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
        )
    )
    private static VoxelShape daamky$noCullingByHiddenBlock(BlockState blockState, Direction direction, Operation<VoxelShape> operation) {
        return Removals.isBlockHidden(blockState.getBlock()) ? Shapes.empty() : (VoxelShape)operation.call(blockState, direction);
    }
}
