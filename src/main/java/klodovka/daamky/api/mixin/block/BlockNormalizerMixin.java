package klodovka.daamky.api.mixin.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.movement.BlockNormalizer;

@Mixin(Block.class)
public abstract class BlockNormalizerMixin {
    @Inject(method = "getFriction", at = @At("RETURN"), cancellable = true)
    private void daamky$normalizeIce(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        BlockNormalizer blockNormalizer = BlockNormalizer.getInstance();
        if (blockNormalizer != null && blockNormalizer.shouldNormalize("ice") && callbackInfoReturnable.getReturnValueF() > 0.6F) {
            callbackInfoReturnable.setReturnValue(0.6F);
        }
    }

    @Inject(method = "getSpeedFactor", at = @At("RETURN"), cancellable = true)
    private void daamky$normalizeVelocity(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        BlockNormalizer blockNormalizer = BlockNormalizer.getInstance();
        if (blockNormalizer != null) {
            if (blockNormalizer.shouldNormalize("soul_sand") && (Object)this == Blocks.SOUL_SAND) {
                callbackInfoReturnable.setReturnValue(1.0F);
            } else {
                if (blockNormalizer.shouldNormalize("honey") && (Object)this == Blocks.HONEY_BLOCK) {
                    callbackInfoReturnable.setReturnValue(1.0F);
                }
            }
        }
    }

    @Inject(method = "getJumpFactor", at = @At("RETURN"), cancellable = true)
    private void daamky$normalizeJump(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        BlockNormalizer blockNormalizer = BlockNormalizer.getInstance();
        if (blockNormalizer != null) {
            if (blockNormalizer.shouldNormalize("soul_sand") && (Object)this == Blocks.SOUL_SAND) {
                callbackInfoReturnable.setReturnValue(1.0F);
            } else {
                if (blockNormalizer.shouldNormalize("honey") && (Object)this == Blocks.HONEY_BLOCK) {
                    callbackInfoReturnable.setReturnValue(1.0F);
                }
            }
        }
    }
}
