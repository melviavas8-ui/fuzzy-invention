package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.animation.HudAnimations;
import klodovka.daamky.client.command.CommandManager;
import klodovka.daamky.client.feature.impl.misc.ChatHelper;
import klodovka.daamky.client.party.PartyCommandCompletion;
import klodovka.daamky.client.feature.component.HudSettingsPopupComponent;
import klodovka.daamky.client.ui.clickgui.component.TextFieldComponent;
import klodovka.daamky.client.render.GuiScale;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void daamky$popupOwnsKeyboard(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        HudSettingsPopupComponent popup = HudSettingsPopupComponent.getInstance();
        if (popup != null && popup.isOpen() && TextFieldComponent.isAnyFocused()) {
            // KeyboardMixin has already delivered editing keys through the event bus.
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void daamky$popupOwnsClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        HudSettingsPopupComponent popup = HudSettingsPopupComponent.getInstance();
        if (popup != null && popup.isHovered(GuiScale.toScaled(event.x()), GuiScale.toScaled(event.y()))) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private long daamky$openedAt;
    @Unique
    private boolean daamky$shifted;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$pushOpenAnimation(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if (this.daamky$openedAt == 0L) {
            this.daamky$openedAt = System.currentTimeMillis();
        }

        float f2 = HudAnimations.INSTANCE.getChatOpenOffset(this.daamky$openedAt);
        if (f2 != 0.0F) {
            drawContext.pose().pushMatrix();
            drawContext.pose().translate(0.0F, f2);
            this.daamky$shifted = true;
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void daamky$popOpenAnimation(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if (this.daamky$shifted) {
            this.daamky$shifted = false;
            drawContext.pose().popMatrix();
        }
    }

    @ModifyVariable(method = "handleChatInput", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String daamky$resolvePartyLogins(String string) {
        return PartyCommandCompletion.resolveMemberName(string);
    }

    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void daamky$executeCommand(String string, boolean flag, CallbackInfo callbackInfo) {
        CommandManager commandManager = Daamky.getInstance().getCommandManager();
        if (commandManager != null && commandManager.handleMessage(string.trim())) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void daamky$copyMessage(MouseButtonEvent click, boolean flag, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (ChatHelper.isCopyEnabled() && ChatHelper.isDoubleClick()) {
            String string = ChatHelper.getHoveredLineText();
            if (string != null) {
                Minecraft.getInstance().keyboardHandler.setClipboard(string);
                callbackInfoReturnable.setReturnValue(true);
            }
        }
    }
}
