package klodovka.daamky.client.feature.component;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.ComponentManager;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.math.TimerUtil;

public final class WindowClickTrackerComponent extends FeatureComponent {
    private final TimerUtil clickTimer = new TimerUtil();
    private volatile boolean windowClosed = false;

    public static WindowClickTrackerComponent getInstance() {
        ComponentManager componentManager = Daamky.getInstance().getComponentManager();
        return componentManager == null ? null : componentManager.getComponent(WindowClickTrackerComponent.class);
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (mc.player != null) {
            if (packetEvent.isGhost()) {
                this.handlePacket(packetEvent.getPacket());
            }
        }
    }

    public void handlePacket(Packet<?> packet) {
        if (packet instanceof ServerboundContainerClickPacket) {
            this.clickTimer.reset();
            this.windowClosed = false;
        } else {
            if (packet instanceof ServerboundContainerClosePacket || packet instanceof ClientboundContainerClosePacket) {
                this.windowClosed = true;
            }
        }
    }

    public boolean isInteracting() {
        if (mc == null) {
            return false;
        } else {
            return !ServerManager.isFunTime() && !ServerManager.isHolyWorld() ? false : !this.clickTimer.hasPassed(250L) && !this.windowClosed;
        }
    }

    public TimerUtil getClickTimer() {
        return this.clickTimer;
    }

    public boolean isWindowClosed() {
        return this.windowClosed;
    }
}
