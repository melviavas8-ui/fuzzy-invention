package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.ui.menu.MainMenuScreen;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void daamky$redirectToMainMenu(CallbackInfo callbackInfo) {
        MainMenuScreen mainMenuScreen = Daamky.getInstance().getMainMenu();
        if (mainMenuScreen != null) {
            Minecraft.getInstance().gui.setScreen(mainMenuScreen);
            callbackInfo.cancel();
        }
    }
}
