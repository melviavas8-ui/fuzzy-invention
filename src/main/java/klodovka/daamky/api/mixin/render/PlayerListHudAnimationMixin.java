package klodovka.daamky.api.mixin.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.HudAnimations;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerListHudAnimationMixin {
    @Shadow
    private boolean visible;
    @Unique
    private boolean daamky$transformed;

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void daamky$trackVisibility(boolean flag, CallbackInfo callbackInfo) {
        if (this.visible != flag) {
            HudAnimations.INSTANCE.setTabListVisible(flag);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$pushAnimation(GuiGraphicsExtractor drawContext, int i, Scoreboard scoreboard, Objective scoreboardObjective, CallbackInfo callbackInfo) {
        this.daamky$transformed = HudAnimations.INSTANCE.beginTabListTransform(drawContext, i);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void daamky$popAnimation(GuiGraphicsExtractor drawContext, int i, Scoreboard scoreboard, Objective scoreboardObjective, CallbackInfo callbackInfo) {
        if (this.daamky$transformed) {
            this.daamky$transformed = false;
            HudAnimations.INSTANCE.endTabListTransform(drawContext);
        }
    }
}
