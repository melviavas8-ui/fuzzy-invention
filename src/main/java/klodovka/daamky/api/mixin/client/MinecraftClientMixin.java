package klodovka.daamky.api.mixin.client;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.event.impl.HotbarSelectEvent;
import klodovka.daamky.client.event.impl.PreRotationEvent;

import klodovka.daamky.client.feature.impl.combat.AimBot;
import klodovka.daamky.client.feature.impl.misc.AutoGamble;
import klodovka.daamky.client.feature.impl.player.NoDelay;
import klodovka.daamky.client.feature.impl.player.Nuker;
import klodovka.daamky.client.render.RenderHooks;
import klodovka.daamky.client.ui.RadialMenu;
import klodovka.daamky.client.util.DarkTitleBar;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    @Shadow
    @Final
    private Window window;

    @Inject(method = "tick", at = @At("HEAD"))
    private void daamky$onClientTick(CallbackInfo callbackInfo) {
        RenderHooks.onClientTick((Minecraft)(Object)this);
    }

    @Inject(
        method = "handleKeybinds",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getInventory()Lnet/minecraft/world/entity/player/Inventory;"),
        cancellable = true
    )
    private void daamky$onHotbarKey(CallbackInfo callbackInfo) {
        HotbarSelectEvent hotbarSelectEvent = new HotbarSelectEvent();
        hotbarSelectEvent.post();
        if (hotbarSelectEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;pick(F)V", shift = Shift.BEFORE))
    private void daamky$preInputRotation(CallbackInfo callbackInfo) {
        Minecraft minecraftClient = (Minecraft)(Object)this;
        if (minecraftClient.player != null && minecraftClient.level != null) {
            PreRotationEvent.getInstance().post();
        }
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void daamky$setDarkMode(CallbackInfo callbackInfo) {
        DarkTitleBar.enableDarkTitleBar(this.window.handle());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void daamky$updateTitle(CallbackInfo callbackInfo) {
        this.window.setTitle(ClientInfo.VERSION_STRING);
    }

    @Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
    private void daamky$getWindowTitle(CallbackInfoReturnable<String> callbackInfoReturnable) {
        callbackInfoReturnable.setReturnValue(ClientInfo.VERSION_STRING);
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void daamky$keepModuleBreaking(boolean flag, CallbackInfo callbackInfo) {
        AutoGamble autoGamble = AutoGamble.getInstance();
        Nuker nuker = Nuker.getInstance();
        boolean flag2;
        if (autoGamble != null) {
            flag2 = autoGamble.isBreaking();
        } else {
            flag2 = false;
        }

        if (nuker != null && nuker.isBreaking()) {
            if (!flag) {
                callbackInfo.cancel();
                return;
            }
        } else if (!flag) {
            if (!flag2) {
                return;
            }

            callbackInfo.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressAutoGambleUse(CallbackInfo callbackInfo) {
        AutoGamble autoGamble = AutoGamble.getInstance();
        if (autoGamble != null && autoGamble.isEating()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressFastExpUse(CallbackInfo callbackInfo) {
        NoDelay noDelay = NoDelay.getInstance();
        if (noDelay != null && noDelay.shouldFastExp()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressAimBotUse(CallbackInfo callbackInfo) {
        AimBot aimBot = AimBot.getInstance();
        if (aimBot != null && aimBot.isFiring()) {
            callbackInfo.cancel();
        }
    }



    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressAttackInSwapWheel(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (RadialMenu.isAnyOpen()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressUseInSwapWheel(CallbackInfo callbackInfo) {
        if (RadialMenu.isAnyOpen()) {
            callbackInfo.cancel();
        }
    }
}
