package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.render.ModelChamsRenderer;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererChamsSceneMixin {
    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void daamky$capturePreEntityScene(CallbackInfo callbackInfo) {
        ModelChamsRenderer.INSTANCE.capturePreScene();
    }
}
