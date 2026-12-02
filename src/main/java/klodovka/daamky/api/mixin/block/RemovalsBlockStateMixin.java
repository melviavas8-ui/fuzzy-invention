package klodovka.daamky.api.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(BlockStateBase.class)
public abstract class RemovalsBlockStateMixin {
    @Shadow
    public abstract Block getBlock();

    @ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
    private RenderShape daamky$hideRemovedBlock(RenderShape blockRenderType) {
        return Removals.isBlockHidden(this.getBlock()) ? RenderShape.INVISIBLE : blockRenderType;
    }
}
