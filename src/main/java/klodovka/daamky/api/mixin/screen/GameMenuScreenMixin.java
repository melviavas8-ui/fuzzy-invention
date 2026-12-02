package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.component.AutoReconnectComponent;
import klodovka.daamky.client.feature.impl.misc.PvPSafe;
import klodovka.daamky.client.lang.Language;

@Mixin(PauseScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    @Shadow
    private Button disconnectButton;
    @Unique
    private Button daamky$reconnectButton;
    @Unique
    private boolean daamky$blocked;

    protected GameMenuScreenMixin(Component text) {
        super(text);
    }

    @Inject(method = "createPauseMenu", at = @At("TAIL"))
    private void daamky$addReconnectButton(CallbackInfo callbackInfo) {
        ServerData serverInfo = this.minecraft.getCurrentServer();
        if (serverInfo != null && !serverInfo.isRealm() && !this.minecraft.isLocalServer()) {
            this.disconnectButton.setWidth(98);
            this.daamky$reconnectButton = this.addRenderableWidget(
                Button.builder(Component.literal(Language.translate("screen.pause.reconnect", "Перезайти")), buttonWidget -> {
                    buttonWidget.active = false;
                    AutoReconnectComponent.getInstance().reconnect();
                }).bounds(this.disconnectButton.getX() + 106, this.disconnectButton.getY(), 98, 20).build()
            );
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$blockLeaveButton(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if (this.disconnectButton != null) {
            PvPSafe pvPSafe = PvPSafe.getInstance();
            boolean flag;
            if (pvPSafe != null && pvPSafe.shouldBlockButton()) {
                flag = true;
            } else {
                flag = false;
                if (!this.daamky$blocked) {
                    return;
                }
            }

            this.disconnectButton.active = !flag;
            if (this.daamky$reconnectButton != null) {
                if (!flag) {
                    this.daamky$reconnectButton.active = true;
                    this.daamky$blocked = flag;
                    return;
                }

                this.daamky$reconnectButton.active = false;
            }

            this.daamky$blocked = flag;
        }
    }
}
