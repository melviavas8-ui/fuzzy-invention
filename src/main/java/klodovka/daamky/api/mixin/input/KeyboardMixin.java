package klodovka.daamky.api.mixin.input;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.event.impl.ScreenMouseClickEvent;
import klodovka.daamky.client.feature.component.HudSettingsPopupComponent;
import klodovka.daamky.client.util.Glfw;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void daamky$hudPopupText(long handle, CharacterEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (handle != mc.getWindow().handle()) return;
        HudSettingsPopupComponent popup = HudSettingsPopupComponent.getInstance();
        if (popup != null && popup.onCharType(event)) ci.cancel();
    }

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void daamky$onKey(long l, int i, KeyEvent keyInput, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        new ScreenMouseClickEvent(Glfw.fromScancode(keyInput.key()), keyInput.keycode(), keyInput.modifiers(), i, minecraftClient.gui != null ? minecraftClient.gui.screen() : null).post();
    }
}
