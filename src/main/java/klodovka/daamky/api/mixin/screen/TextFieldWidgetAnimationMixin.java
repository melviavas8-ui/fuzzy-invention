package klodovka.daamky.api.mixin.screen;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.HudAnimations;

@Mixin(EditBox.class)
public abstract class TextFieldWidgetAnimationMixin {
    @Shadow
    private String value;
    @Shadow
    private int displayPos;
    @Shadow
    private int cursorPos;
    @Unique
    private long daamky$typedAt;
    @Unique
    private int daamky$typedCursor = -1;
    @Unique
    private int daamky$typedLength = -1;
    @Unique
    private int daamky$lengthBeforeWrite;

    @Shadow
    private FormattedCharSequence applyFormat(String string, int i) {
        throw new AssertionError();
    }

    @Inject(method = "insertText", at = @At("HEAD"))
    private void daamky$beforeWrite(String string, CallbackInfo callbackInfo) {
        this.daamky$lengthBeforeWrite = this.value.length();
    }

    @Inject(method = "insertText", at = @At("TAIL"))
    private void daamky$markTyped(String string, CallbackInfo callbackInfo) {
        if (this.value.length() == this.daamky$lengthBeforeWrite + 1) {
            this.daamky$typedAt = System.currentTimeMillis();
            this.daamky$typedCursor = this.cursorPos;
            this.daamky$typedLength = this.value.length();
        }
    }

    @Redirect(
        method = "extractWidgetRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            ordinal = 0
        )
    )
    private void daamky$revealTypedChar(
        GuiGraphicsExtractor drawContext, Font textRenderer, FormattedCharSequence orderedText, int i, int i2, int i3, boolean flag, @Local(ordinal = 1) String string
    ) {
        boolean flag2 = this.cursorPos == this.daamky$typedCursor && this.value.length() == this.daamky$typedLength;
        boolean flag3 = this.cursorPos - this.displayPos == string.length();
        float f = flag2 && flag3 ? HudAnimations.INSTANCE.getTypingProgress(this.daamky$typedAt) : 1.0F;
        if (!(f >= 1.0F) && !string.isEmpty()) {
            int i4 = string.offsetByCodePoints(string.length(), -1);
            int i5 = i;
            if (i4 > 0) {
                FormattedCharSequence orderedText2 = this.applyFormat(string.substring(0, i4), this.displayPos);
                drawContext.text(textRenderer, orderedText2, i, i2, i3, flag);
                i5 = i + textRenderer.width(orderedText2);
            }

            FormattedCharSequence orderedText3 = this.applyFormat(string.substring(i4), this.displayPos + i4);
            Matrix3x2fStack matrix3x2fStack = drawContext.pose();
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.translate(0.0F, (1.0F - f) * -3.0F);
            drawContext.text(textRenderer, orderedText3, i5, i2, ARGB.color(Math.max(4, (int)(f * 255.0F)), i3), flag);
            matrix3x2fStack.popMatrix();
        } else {
            drawContext.text(textRenderer, orderedText, i, i2, i3, flag);
        }
    }
}
