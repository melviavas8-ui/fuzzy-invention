package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.animation.ContainerAnimations;
import klodovka.daamky.client.event.impl.SetScreenEvent;
import klodovka.daamky.client.feature.impl.hud.Hotbar;
import klodovka.daamky.client.feature.impl.hud.Watermark;
import klodovka.daamky.client.feature.impl.misc.FreeCam;
import klodovka.daamky.client.feature.impl.misc.StreamerMode;
import klodovka.daamky.client.feature.impl.render.Crosshair;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.render.FoodSaturationOverlay;
import klodovka.daamky.client.render.GuiScale;
import klodovka.daamky.client.render.RenderHooks;
import klodovka.daamky.client.ui.RadialMenu;

@Mixin(Gui.class)
public abstract class InGameHudMixin {
    @Shadow
    private Screen screen;

    @Unique
    private float daamky$hudLift;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    public void setScreenHook(Screen screen, CallbackInfo callbackInfo) {
        SetScreenEvent setScreenEvent = new SetScreenEvent(screen);
        setScreenEvent.post();
        if (setScreenEvent.isCancelled() && setScreenEvent.getScreen() == screen) {
            callbackInfo.cancel();
        }
    }

    @Inject(
        method = "setScreen",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = 181)
    )
    private void daamky$onScreenChanged(Screen screen, CallbackInfo callbackInfo) {
        ContainerAnimations.INSTANCE.onScreenChange(this.screen, screen);
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
        )
    )
    private void daamky$render2D(Hud hud, GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, Operation<Void> original) {
        RenderHooks.renderPreOverlay(drawContext, renderTickCounter);
        original.call(hud, drawContext, renderTickCounter);
        RenderHooks.renderOverlay(drawContext, renderTickCounter);
    }

}
