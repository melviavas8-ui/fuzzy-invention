package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.ui.menu.MainMenuScreen;

@Mixin(AccessibilityOnboardingScreen.class)
public abstract class AccessibilityOnboardingScreenMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void daamky$skipOnboarding(CallbackInfo callbackInfo) {
        MainMenuScreen mainMenuScreen = Daamky.getInstance().getMainMenu();
        if (mainMenuScreen != null) {
            Minecraft minecraftClient = Minecraft.getInstance();
            minecraftClient.options.onboardingAccessibilityFinished();
            minecraftClient.gui.setScreen(mainMenuScreen);
            callbackInfo.cancel();
        }
    }
}
