package klodovka.daamky.api.mixin.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HoneyBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.movement.BlockNormalizer;

@Mixin(HoneyBlock.class)
public abstract class HoneyBlockMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void daamky$normalizeHoney(BlockState blockState, Level world, BlockPos blockPos, Entity entity, InsideBlockEffectApplier entityCollisionHandler, boolean flag, CallbackInfo callbackInfo) {
        BlockNormalizer blockNormalizer = BlockNormalizer.getInstance();
        if (blockNormalizer != null && blockNormalizer.shouldNormalize("honey") && entity == Minecraft.getInstance().player) {
            callbackInfo.cancel();
        }
    }
}
