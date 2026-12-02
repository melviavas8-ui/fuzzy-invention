package klodovka.daamky.client.server.donut;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.WorldTickEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.feature.component.MovementPauseComponent;
import klodovka.daamky.client.server.ServerManager;
import klodovka.daamky.client.util.chat.ChatMessageUtil;

public final class DonutMenuCommandFallback extends FeatureComponent {
    private volatile QuickAction pendingCommand;
    private volatile long commandSentTime;
    private long lastFallbackTime;

    @EventHandler(priority = 500)
    public void onPacket(PacketEvent packetEvent) {
        Packet packet = packetEvent.getPacket();
        if (packetEvent.isReceive()) {
            if (this.pendingCommand != null && this.isServerResponse(packet)) {
                this.pendingCommand = null;
            }
        } else if (packet instanceof ServerboundChatCommandPacket commandExecutionC2SPacket && mc.isSameThread() && mc.player != null && ServerManager.isDonut()) {
            QuickAction quickAction = MovementPauseComponent.isPaused() ? null : QuickAction.byId(commandExecutionC2SPacket.command());
            long l = System.currentTimeMillis();
            if (quickAction != null && quickAction != this.pendingCommand && l - this.lastFallbackTime >= 5000L) {
                this.pendingCommand = quickAction;
                this.commandSentTime = l;
            }
        }
    }

    private boolean isServerResponse(Packet<?> packet) {
        return packet instanceof ClientboundSystemChatPacket gameMessageS2CPacket && !gameMessageS2CPacket.overlay() && ChatMessageUtil.isErrorMessage(ChatMessageUtil.getPlainText(gameMessageS2CPacket))
            ? true
            : packet instanceof ClientboundOpenScreenPacket || packet instanceof ClientboundContainerClosePacket;
    }

    @EventHandler
    public void onTick(WorldTickEvent worldTickEvent) {
        QuickAction quickAction = this.pendingCommand;
        if (quickAction != null && System.currentTimeMillis() - this.commandSentTime >= Math.max(1500, ServerManager.getPing() * 3)) {
            this.pendingCommand = null;
            if (quickAction.run()) {
                this.lastFallbackTime = System.currentTimeMillis();
            }
        }
    }

    @EventHandler
    public void onWorldJoin(GameJoinEvent gameJoinEvent) {
        this.pendingCommand = null;
    }
}
