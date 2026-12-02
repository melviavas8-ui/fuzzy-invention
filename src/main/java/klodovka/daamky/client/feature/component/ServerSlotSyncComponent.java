package klodovka.daamky.client.feature.component;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import klodovka.daamky.api.mixin.accessor.PlayerInventoryAccessor;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.util.math.StopWatch;

public class ServerSlotSyncComponent extends FeatureComponent {
    public static boolean active;
    public boolean serverChanged;
    public int targetSlot = -1;
    public final StopWatch timer = new StopWatch();

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (!packetEvent.isSend()) {
            Packet packet = packetEvent.getPacket();
            if (packet instanceof ClientboundSetHeldSlotPacket) {
                this.serverChanged = true;
            }
        }
    }

    @EventHandler(priority = 500)
    public void onTick(TickEvent tickEvent) {
        if (this.serverChanged && this.targetSlot != -1) {
            active = true;
            ((PlayerInventoryAccessor)mc.player.getInventory()).daamky$setSelectedSlot(this.targetSlot);
            if (this.timer.hasPassed(200.0)) {
                this.serverChanged = false;
                this.targetSlot = -1;
                active = false;
                return;
            }
        } else {
            reset();
        }
    }

    public static void reset() {
        Daamky.getInstance().getComponentManager().getComponent(ServerSlotSyncComponent.class).timer.reset();
    }

    public static void setTargetSlot(int i) {
        Daamky.getInstance().getComponentManager().getComponent(ServerSlotSyncComponent.class).targetSlot = i;
    }
}
