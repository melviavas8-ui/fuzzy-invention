package klodovka.daamky.client.feature.component;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.config.KdStats;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.EntityRemoveEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.FeatureComponent;

public final class KillDeathTrackerComponent extends FeatureComponent {
    private Player lastAttacked;
    private boolean dead;

    public static KillDeathTrackerComponent getInstance() {
        return Daamky.getInstance().getComponentManager().getComponent(KillDeathTrackerComponent.class);
    }

    @EventHandler
    public void onAttack(AttackEntityEvent attackEntityEvent) {
        if (attackEntityEvent.getTarget() instanceof Player playerEntity) {
            this.lastAttacked = playerEntity;
        }
    }

    @EventHandler
    public void onEntityRemove(EntityRemoveEvent entityRemoveEvent) {
        if (mc.player != null && this.lastAttacked != null && entityRemoveEvent.getEntity() == this.lastAttacked) {
            if (entityRemoveEvent.getReason() == RemovalReason.KILLED || this.lastAttacked.getHealth() <= 0.0F || this.lastAttacked.isDeadOrDying()) {
                String string = this.getServerAddress();
                if (string != null) {
                    KdStats.addKill(string);
                }

                this.lastAttacked = null;
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && packetEvent.getPacket() instanceof ClientboundSetHealthPacket healthUpdateS2CPacket) {
            if (healthUpdateS2CPacket.getHealth() > 0.0F) {
                this.dead = false;
            } else if (!this.dead) {
                this.dead = true;
                String string = this.getServerAddress();
                if (string != null) {
                    KdStats.addDeath(string);
                }

                this.lastAttacked = null;
            }
        }
    }

    public String getKdRatioText() {
        String string = this.getServerAddress();
        if (string == null) {
            return "0.0";
        }

        double d = KdStats.getKdRatio(string);
        return String.format("%.2f", d).replace(',', '.');
    }

    private String getServerAddress() {
        if (mc.isLocalServer()) {
            return null;
        }

        ServerData serverInfo = mc.getCurrentServer();
        return serverInfo != null ? serverInfo.ip : null;
    }
}
