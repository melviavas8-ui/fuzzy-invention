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

@Mixin(Hud.class)
public abstract class HudMixin {
    @Unique private float daamky$hudLift;

    @Inject(method = "extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), cancellable = true)
    private void daamky$removeScoreboard(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("scoreboard")) {
            callbackInfo.cancel();
        }
    }

    @Redirect(
        method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/scores/Scoreboard;listPlayerScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;"
        )
    )
    private Collection<PlayerScoreEntry> daamky$filterScoreboard(Scoreboard scoreboard, Objective scoreboardObjective) {
        return StreamerMode.filterScoreboardEntries(scoreboard, scoreboard.listPlayerScores(scoreboardObjective));
    }

    @Redirect(
        method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/scores/Objective;getDisplayName()Lnet/minecraft/network/chat/Component;")
    )
    private Component daamky$scoreboardTitle(Objective scoreboardObjective) {
        return StreamerMode.replaceScoreboardTitle(scoreboardObjective.getDisplayName());
    }

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void daamky$customHotbar(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        if (Hotbar.isActive()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractPlayerHealth", at = @At("HEAD"), cancellable = true)
    private void daamky$customStatusBars(GuiGraphicsExtractor drawContext, CallbackInfo callbackInfo) {
        if (Hotbar.isStatusShown()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractFood", at = @At("RETURN"))
    private void daamky$renderSaturation(GuiGraphicsExtractor drawContext, Player playerEntity, int i, int i2, CallbackInfo callbackInfo) {
        if (FoodSaturationOverlay.shouldRender(playerEntity)) {
            FoodSaturationOverlay.render(drawContext, playerEntity, i, i2);
        }
    }

    @WrapOperation(
        method = "extractPlayerHealth",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractAirBubbles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;III)V"
        )
    )
    private void daamky$liftAirAboveSaturation(Hud inGameHud, GuiGraphicsExtractor drawContext, Player playerEntity, int i, int i2, int i3, Operation<Void> operation) {
        boolean flag;
        if (i == 0) {
            flag = FoodSaturationOverlay.shouldRender(playerEntity);
        } else {
            flag = false;
        }

        operation.call(inGameHud, drawContext, playerEntity, i, flag ? i2 - 10 : i2, i3);
    }

    @Inject(method = "extractVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void daamky$customMountHealth(GuiGraphicsExtractor drawContext, CallbackInfo callbackInfo) {
        if (Hotbar.isStatusShown()) {
            callbackInfo.cancel();
        }
    }

    @Redirect(
        method = "extractHotbarAndDecorations",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"
        )
    )
    private void daamky$customExperienceLevel(GuiGraphicsExtractor drawContext, Font textRenderer, int i) {
        if (!Hotbar.isStatusShown()) {
            ContextualBar.extractExperienceLevel(drawContext, textRenderer, i);
        }
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"))
    private void daamky$liftBottomHud(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        this.daamky$hudLift = GuiScale.applyScale(Watermark.getBottomOffset());
        if (!(this.daamky$hudLift <= 0.0F)) {
            drawContext.pose().pushMatrix();
            drawContext.pose().translate(0.0F, -this.daamky$hudLift);
        }
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
    private void daamky$restoreBottomHud(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        if (!(this.daamky$hudLift <= 0.0F)) {
            drawContext.pose().popMatrix();
            this.daamky$hudLift = 0.0F;
        }
    }

    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void daamky$removeNauseaOverlay(GuiGraphicsExtractor drawContext, float f, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("bad_effects")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void daamky$hideStatusEffectOverlay(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        callbackInfo.cancel();
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void daamky$hideCrosshairFreecam(GuiGraphicsExtractor drawContext, DeltaTracker renderTickCounter, CallbackInfo callbackInfo) {
        FreeCam freeCam = FreeCam.getInstance();
        if (freeCam != null && freeCam.isEnabled()) {
            callbackInfo.cancel();
        } else if (RadialMenu.isAnyOpen()) {
            callbackInfo.cancel();
        } else {
            if (Crosshair.isActive()) {
                Crosshair.renderCrosshair(drawContext);
                callbackInfo.cancel();
            }
        }
    }
}
