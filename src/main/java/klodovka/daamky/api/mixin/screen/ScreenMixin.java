package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.component.HudSettingsPopupComponent;
import klodovka.daamky.client.feature.impl.misc.QuickInteract;
import klodovka.daamky.client.feature.impl.render.hand.HandOffset;
import klodovka.daamky.client.render.GuiScale;
import klodovka.daamky.client.render.RenderHooks;
import klodovka.daamky.client.ui.clickgui.ClickGuiScreen;
import klodovka.daamky.client.ui.lite.LiteClickGuiScreen;
import klodovka.daamky.client.ui.menu.MainMenuScreen;
import klodovka.daamky.client.ui.screen.LanguageScreen;
import klodovka.daamky.client.ui.screen.ScreenElement;
import klodovka.daamky.client.ui.screen.ScriptScreen;
import klodovka.daamky.client.ui.screen.settings.SettingsScreen;

@Mixin(Screen.class)
public abstract class ScreenMixin implements ScreenElement {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void daamky$beginScreenRender(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if ((Object)this instanceof ClickGuiScreen
            || (Object)this instanceof LiteClickGuiScreen
            || (Object)this instanceof MainMenuScreen
            || (Object)this instanceof SettingsScreen
            || (Object)this instanceof LanguageScreen
            || (Object)this instanceof ScriptScreen) {
            RenderHooks.beginScreenRender(drawContext);
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void daamky$endScreenRender(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if ((Object)this instanceof ClickGuiScreen
            || (Object)this instanceof LiteClickGuiScreen
            || (Object)this instanceof MainMenuScreen
            || (Object)this instanceof SettingsScreen
            || (Object)this instanceof LanguageScreen
            || (Object)this instanceof ScriptScreen) {
            RenderHooks.endScreenRender();
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void daamky$renderHudSettingsOverChat(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if ((Object)this instanceof ChatScreen) {
            HudSettingsPopupComponent hudSettingsPopupComponent = HudSettingsPopupComponent.getInstance();
            if (hudSettingsPopupComponent != null && (hudSettingsPopupComponent.isOpen() || hudSettingsPopupComponent.isVisible())) {
                int i3 = (int)GuiScale.toScaled(i);
                int i4 = (int)GuiScale.toScaled(i2);
                GuiScale.push(drawContext);

                try {
                    hudSettingsPopupComponent.render(drawContext, i3, i4, f);
                } finally {
                    GuiScale.pop(drawContext);
                }
            }
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void daamky$renderHandEditor(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if ((Object)this instanceof ChatScreen) {
            HandOffset handOffset = HandOffset.getInstance();
            if (handOffset != null && handOffset.isEditorActive()) {
                float f2 = GuiScale.toScaled(i);
                float f3 = GuiScale.toScaled(i2);
                GuiScale.push(drawContext);

                try {
                    handOffset.renderEditor(drawContext, f2, f3);
                } finally {
                    GuiScale.pop(drawContext);
                }
            }
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void daamky$renderQuickInteract(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if ((Object)this instanceof ChatScreen || (Object)this instanceof ClickGuiScreen) {
            QuickInteract quickInteract = QuickInteract.getInstance();
            if (quickInteract != null && quickInteract.isEnabled() && quickInteract.isInteracting()) {
                int i3 = (int)GuiScale.toScaled(i);
                int i4 = (int)GuiScale.toScaled(i2);
                GuiScale.push(drawContext);

                try {
                    quickInteract.renderInChat(drawContext, i3, i4, f);
                } finally {
                    GuiScale.pop(drawContext);
                }
            }
        }
    }

    @Inject(method = "handleDelayedNarration", at = @At("HEAD"), cancellable = true)
    private void daamky$disableNarration(CallbackInfo callbackInfo) {
        callbackInfo.cancel();
    }
}
