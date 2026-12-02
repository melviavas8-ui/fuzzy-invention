package klodovka.daamky.client.feature.impl.misc;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.ContainerInput;
import klodovka.daamky.api.mixin.accessor.InactivityFpsLimiterAccessor;
import klodovka.daamky.api.mixin.client.MinecraftClientAccessor;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.feature.component.ThrowComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.setting.ModeSetting;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.setting.Unit;
import klodovka.daamky.client.util.ActionSequence;
import klodovka.daamky.client.util.math.TimerUtil;

@FeatureInfo(name = "AntiAFK", displayName = "feature.impl.misc.antiafk", category = Category.MISC, subcategory = Subcategory.MISC_SERVER)
public final class AntiAFK extends Feature {
    private final ModeSetting afkBypassMode = new ModeSetting("antiafk.afkBypassMode", new String[]{"funtime", "default"}).setValue("default");
    private final NumberSetting afkSeconds = new NumberSetting("antiafk.afkSeconds", 60.0F, 5.0F, 600.0F, 1.0F, Unit.SECOND);
    TimerUtil actionTimer = new TimerUtil();
    private final ActionSequence scheduler = new ActionSequence();

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (!ServerManager.isNullWorld()) {
            this.scheduler.tick();
            if (this.isAfk() && this.actionTimer.hasPassed(10000L)) {
                this.actionTimer.reset();
                if (mc.gui.screen() != null) {
                    mc.player.closeContainer();
                }

                if (this.afkBypassMode.is("funtime")) {
                    mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 0, 0, ContainerInput.PICKUP, mc.player);
                    mc.player.connection.send(new ServerboundContainerClosePacket(0));
                } else {
                    if (this.afkBypassMode.is("default")) {
                        if (mc.player.onGround()) {
                            ThrowComponent.rotationTimer.setDelay(42L);
                        }

                        ((MinecraftClientAccessor)mc).daamky$invokeDoAttack();
                        mc.player.getInventory().setSelectedSlot((mc.player.getInventory().getSelectedSlot() + 1) % 9);
                        this.scheduler
                            .clear()
                            .addTicked(0, () -> mc.player.getInventory().setSelectedSlot((mc.player.getInventory().getSelectedSlot() + 8) % 9));
                    }
                }
            }
        }
    }

    public boolean isAfk() {
        FramerateLimitTracker inactivityFpsLimiter = mc.getFramerateLimitTracker();
        if (inactivityFpsLimiter == null) {
            return false;
        }

        long l = ((InactivityFpsLimiterAccessor)inactivityFpsLimiter).daamky$getLastInputTime();
        return Util.getMillis() - l > (long)(this.afkSeconds.getValue() * 1000.0F);
    }
}
