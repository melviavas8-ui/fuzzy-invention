package klodovka.daamky.api.mixin.render;

import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.duck.GuiItemAlphaHolder;
import klodovka.daamky.client.render.GuiRenderUtil;

@Mixin(GuiItemRenderState.class)
public abstract class ItemGuiElementRenderStateMixin implements GuiItemAlphaHolder {
    @Unique
    private float daamky$alpha = 1.0F;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void daamky$captureAlpha(CallbackInfo callbackInfo) {
        this.daamky$alpha = GuiRenderUtil.getItemAlpha();
    }

    @Override
    public float daamky$guiItemAlpha() {
        return this.daamky$alpha;
    }
}
