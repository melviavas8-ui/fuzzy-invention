package klodovka.daamky.api.mixin.render;

import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.ScreenArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.render.GuiOverlapUtil;

@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateMixin {
    @Redirect(
        method = "navigateToAboveHighestElementWithIntersectingBounds",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;hasIntersection(Lnet/minecraft/client/gui/navigation/ScreenRectangle;Ljava/util/List;)Z"
        )
    )
    private boolean daamky$gridAnyIntersect(GuiRenderState guiRenderState, ScreenRectangle screenRect, List<? extends ScreenArea> list) {
        return GuiOverlapUtil.overlapsAny(screenRect, list);
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void daamky$resetLayeringGrid(CallbackInfo callbackInfo) {
        GuiOverlapUtil.reset();
    }
}
