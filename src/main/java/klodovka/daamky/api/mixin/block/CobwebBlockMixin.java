package klodovka.daamky.api.mixin.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.movement.NoWeb;

@Mixin(WebBlock.class)
public abstract class CobwebBlockMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void daamky$noWeb(BlockState blockState, Level world, BlockPos blockPos, Entity entity, InsideBlockEffectApplier entityCollisionHandler, boolean flag, CallbackInfo callbackInfo) {
        NoWeb noWeb = NoWeb.getInstance();
        if (noWeb != null && noWeb.isIgnoringWeb() && entity == Minecraft.getInstance().player) {
            callbackInfo.cancel();
            noWeb.breakWeb(blockPos);
        }
    }
}
