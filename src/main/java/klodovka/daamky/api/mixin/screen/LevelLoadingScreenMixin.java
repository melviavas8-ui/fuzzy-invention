package klodovka.daamky.api.mixin.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.lang.Language;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
    @Shadow
    private LevelLoadTracker loadTracker;
    @Unique
    private Button daamky$cancelButton;

    protected LevelLoadingScreenMixin(Component text) {
        super(text);
    }

    @Override
    public void init() {
        super.init();
        if (this.minecraft != null && !this.minecraft.isLocalServer()) {
            this.daamky$cancelButton = this.addRenderableWidget(
                Button.builder(
                        Component.literal(Language.translate("menu.cancel", "Отмена")), buttonWidget -> this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE)
                    )
                    .bounds(this.width / 2 - 100, this.daamky$cancelY(), 200, 20)
                    .build()
            );
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$repositionCancel(GuiGraphicsExtractor drawContext, int i, int i2, float f, CallbackInfo callbackInfo) {
        if (this.daamky$cancelButton != null) {
            this.daamky$cancelButton.setY(this.daamky$cancelY());
        }
    }

    @Unique
    private int daamky$cancelY() {
        ChunkLoadStatusView chunkLoadMap = this.loadTracker == null ? null : this.loadTracker.statusView();
        int i = chunkLoadMap == null ? 0 : chunkLoadMap.radius() * 2 + 1;
        return this.height / 2 + i + 12;
    }
}
