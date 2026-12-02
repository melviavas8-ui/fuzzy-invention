package klodovka.daamky.api.mixin.input;

import com.mojang.blaze3d.platform.Window;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.event.impl.HotbarSelectEvent;
import klodovka.daamky.client.event.impl.ScreenKeyEvent;
import klodovka.daamky.client.event.impl.ScreenMouseScrollEvent;
import klodovka.daamky.client.feature.impl.misc.AutoBuild;
import klodovka.daamky.client.render.GuiScale;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Inject(
        method = "onScroll",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getInventory()Lnet/minecraft/world/entity/player/Inventory;"),
        cancellable = true
    )
    private void daamky$onHotbarScroll(long l, double d, double d2, CallbackInfo callbackInfo) {
        HotbarSelectEvent hotbarSelectEvent = new HotbarSelectEvent();
        hotbarSelectEvent.post();
        if (hotbarSelectEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"))
    private void daamky$onMouseButton(long l, MouseButtonInfo mouseInput, int i, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        Window window = minecraftClient.getWindow();
        double d = window.getScreenWidth() == 0 ? 0.0 : minecraftClient.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double d2 = window.getScreenHeight() == 0 ? 0.0 : minecraftClient.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        double d3 = GuiScale.toScaled(d);
        double d4 = GuiScale.toScaled(d2);
        new ScreenKeyEvent(klodovka.daamky.client.util.Glfw.fromMouseButton(mouseInput.button()), i, mouseInput.modifiers(), minecraftClient.gui != null ? minecraftClient.gui.screen() : null, d3, d4).post();
    }

    @Inject(method = "onDrop", at = @At("HEAD"))
    private void daamky$onFilesDropped(long l, List<String> paths, CallbackInfo callbackInfo) {
        AutoBuild.importFiles(paths.stream().map(s -> {
            try {
                return Path.of(s);
            } catch (Exception e) {
                return null;
            }
        }).filter(Objects::nonNull).toList());
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void daamky$onMouseScroll(long l, double d, double d2, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (l == minecraftClient.getWindow().handle()) {
            Window window = minecraftClient.getWindow();
            double d3 = window.getScreenWidth() == 0 ? 0.0 : minecraftClient.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
            double d4 = window.getScreenHeight() == 0 ? 0.0 : minecraftClient.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
            double d5 = GuiScale.toScaled(d3);
            double d6 = GuiScale.toScaled(d4);
            ScreenMouseScrollEvent screenMouseScrollEvent = new ScreenMouseScrollEvent(d5, d6, d, d2, minecraftClient.gui != null ? minecraftClient.gui.screen() : null);
            screenMouseScrollEvent.post();
            if (screenMouseScrollEvent.isCancelled()) {
                callbackInfo.cancel();
            }
        }
    }
}
