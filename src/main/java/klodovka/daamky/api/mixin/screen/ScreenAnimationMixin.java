package klodovka.daamky.api.mixin.screen;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.ContainerAnimations;

@Mixin(Screen.class)
public abstract class ScreenAnimationMixin {
    @Unique
    private boolean daamky$suspended;
    @Unique
    private boolean daamky$subtitlesSuspended;

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void daamky$beginShift(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        ContainerAnimations.INSTANCE.beginRender(drawContext, (Screen)(Object)this);
    }

    @Inject(
        method = "extractRenderStateWithTooltipAndSubtitles",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = Shift.AFTER)
    )
    private void daamky$endShift(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        ContainerAnimations.INSTANCE.endRender(drawContext);
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"))
    private void daamky$suspendGradient(GuiGraphicsExtractor drawContext, CallbackInfo callbackInfo) {
        this.daamky$suspended = ContainerAnimations.INSTANCE.popIfPushed(drawContext);
    }

    @Inject(method = "extractTransparentBackground", at = @At("TAIL"))
    private void daamky$resumeGradient(GuiGraphicsExtractor drawContext, CallbackInfo callbackInfo) {
        if (this.daamky$suspended) {
            this.daamky$suspended = false;
            ContainerAnimations.INSTANCE.applyTranslation(drawContext);
        }
    }

    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", at = @At("HEAD"))
    private void daamky$suspendDarkening(GuiGraphicsExtractor drawContext, int i, int i2, int i3, int i4, CallbackInfo callbackInfo) {
        this.daamky$suspended = ContainerAnimations.INSTANCE.popIfPushed(drawContext);
    }

    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", at = @At("TAIL"))
    private void daamky$resumeDarkening(GuiGraphicsExtractor drawContext, int i, int i2, int i3, int i4, CallbackInfo callbackInfo) {
        if (this.daamky$suspended) {
            this.daamky$suspended = false;
            ContainerAnimations.INSTANCE.applyTranslation(drawContext);
        }
    }

    @Inject(method = "extractBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDeferredSubtitles()V"))
    private void daamky$suspendSubtitles(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        this.daamky$subtitlesSuspended = ContainerAnimations.INSTANCE.popIfPushed(drawContext);
    }

    @Inject(
        method = "extractBackground",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDeferredSubtitles()V", shift = Shift.AFTER)
    )
    private void daamky$resumeSubtitles(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if (this.daamky$subtitlesSuspended) {
            this.daamky$subtitlesSuspended = false;
            ContainerAnimations.INSTANCE.applyTranslation(drawContext);
        }
    }

    @ModifyArg(
        method = "extractTransparentBackground",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V"),
        index = 4
    )
    private int daamky$fadeBackdropTop(int i) {
        return ContainerAnimations.INSTANCE.applyFade(i, (Screen)(Object)this);
    }

    @ModifyArg(
        method = "extractTransparentBackground",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V"),
        index = 5
    )
    private int daamky$fadeBackdropBottom(int i) {
        return ContainerAnimations.INSTANCE.applyFade(i, (Screen)(Object)this);
    }

    @Redirect(
        method = "extractMenuBackgroundTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
        )
    )
    private static void daamky$fadeDarkening(
        GuiGraphicsExtractor drawContext, RenderPipeline renderPipeline, Identifier identifier, int i, int i2, float f, float f2, int i3, int i4, int i5, int i6
    ) {
        drawContext.blit(renderPipeline, identifier, i, i2, f, f2, i3, i4, i5, i6, ContainerAnimations.INSTANCE.getFadeColor());
    }
}
