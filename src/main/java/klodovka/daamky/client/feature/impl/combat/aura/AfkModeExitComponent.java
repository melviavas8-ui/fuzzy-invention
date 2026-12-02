package klodovka.daamky.client.feature.impl.combat.aura;

import java.util.Locale;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.FeatureComponent;
import klodovka.daamky.client.server.AuctionUtil;
import klodovka.daamky.client.util.math.StopWatch;

public final class AfkModeExitComponent extends FeatureComponent {
    private static final long HOLD_DURATION_MS = 250L;
    private final StopWatch holdTimer = new StopWatch();
    private volatile boolean afkDetected;
    private boolean holdingForward;

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundSystemChatPacket gameMessageS2CPacket) {
            if (gameMessageS2CPacket.content().getString().toLowerCase(Locale.ROOT).contains("режиме afk")) {
                this.afkDetected = true;
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.player == null) {
            this.releaseForward();
        } else {
            if (this.afkDetected) {
                this.afkDetected = false;
                AuctionUtil.closeScreen();
                this.holdTimer.reset();
                this.holdingForward = true;
            }

            if (this.holdingForward) {
                if (this.holdTimer.isElapsed(250L)) {
                    this.releaseForward();
                } else {
                    mc.options.keyUp.setDown(true);
                }
            }
        }
    }

    private void releaseForward() {
        if (this.holdingForward) {
            this.holdingForward = false;
            mc.options.keyUp.setDown(false);
        }
    }
}
