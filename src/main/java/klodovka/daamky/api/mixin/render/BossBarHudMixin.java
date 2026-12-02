package klodovka.daamky.api.mixin.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(BossHealthOverlay.class)
public abstract class BossBarHudMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void daamky$removeBossBar(GuiGraphicsExtractor drawContext, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("bossbar")) {
            callbackInfo.cancel();
        }
    }
}
