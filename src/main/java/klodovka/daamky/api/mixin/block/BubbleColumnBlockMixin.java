package klodovka.daamky.api.mixin.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.util.compat.ProtocolUtil;

@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnBlockMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void daamky$legacyBubbleColumn(
        BlockState blockState, Level world, BlockPos blockPos, Entity entity, InsideBlockEffectApplier entityCollisionHandler, boolean flag, CallbackInfo callbackInfo
    ) {
        if (entity == Minecraft.getInstance().player && ProtocolUtil.isLegacyServer()) {
            callbackInfo.cancel();
        }
    }
}
