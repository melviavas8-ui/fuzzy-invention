package klodovka.daamky.api.mixin.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.BlockCollisionEvent;

@Mixin(BlockCollisions.class)
public abstract class BlockCollisionSpliteratorMixin {
    @Redirect(
        method = "computeNext",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
    )
    private BlockState daamky$onBlockCollision(BlockGetter blockView, BlockPos blockPos) {
        BlockState blockState = blockView.getBlockState(blockPos);
        if (!Daamky.getEventBus().hasListeners(BlockCollisionEvent.class)) {
            return blockState;
        } else {
            return blockView instanceof LevelChunk && ((LevelChunk)blockView).getLevel().isClientSide() ? BlockCollisionEvent.fire(blockPos, blockState) : blockState;
        }
    }
}
