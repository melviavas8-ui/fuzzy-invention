package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(LevelExtractor.class)
public abstract class WorldRendererRemovalsMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "extractBlockOutline", at = @At("RETURN"))
    private void daamky$hideRemovedBlockOutline(Camera camera, LevelRenderState worldRenderState, CallbackInfo callbackInfo) {
        if (worldRenderState.blockOutlineRenderState != null && Removals.isBlockHidden(this.level.getBlockState(worldRenderState.blockOutlineRenderState.pos()).getBlock())) {
            worldRenderState.blockOutlineRenderState = null;
        }
    }
}
