package klodovka.daamky.client.feature.impl.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.VecDelta;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.Render3DEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.render.world.Render3DUtil;
import klodovka.daamky.client.setting.NumberSetting;
import klodovka.daamky.client.util.color.ColorUtil;
import klodovka.daamky.client.util.color.Theme;

@FeatureInfo(
    name = "BackTrack",
    description = "feature.impl.combat.backtrack",
    displayName = "feature.impl.combat.backtrack",
    category = Category.COMBAT,
    subcategory = Subcategory.COMBAT_TWEAKS
)
public class BackTrack extends Feature {
    public final NumberSetting delayMs = new NumberSetting("option.backtrack.delay_ms", 200.0F, 10.0F, 600.0F, 10.0F);
    private Vec3 lastPosition = null;
    private Vec3 serverPosition = null;
    private final List<BackTrack.DelayedPacket> delayedPackets = new CopyOnWriteArrayList<>();

    @Override
    public void onDisable() {
        this.delayedPackets.clear();
        this.lastPosition = null;
        super.onDisable();
    }

    @Override
    public void onEnable() {
        this.releaseAll();
        this.lastPosition = null;
        super.onEnable();
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive() && mc.level != null && mc.player != null) {
            Packet packet = packetEvent.getPacket();
            if (this.isMovementPacket(packet)) {
                if (this.isTargetPacket(packet)) {
                    if (this.shouldDelay(packet)) {
                        Vec3 vec3d = this.getPacketPosition(packet);
                        if (vec3d != null) {
                            this.serverPosition = vec3d;
                        }

                        this.delayedPackets.add(new BackTrack.DelayedPacket(packet));
                        packetEvent.cancel();
                    }
                }
            }
        }
    }

    private boolean isMovementPacket(Packet<?> packet) {
        return packet instanceof ClientboundMoveEntityPacket || packet instanceof ClientboundTeleportEntityPacket || packet instanceof ClientboundEntityPositionSyncPacket;
    }

    private boolean isTargetPacket(Packet<?> packet) {
        if (mc.level == null) {
            return false;
        }

        AttackAura attackAura = AttackAura.getInstance();
        if (attackAura.target == null) {
            return false;
        }

        int i = -1;
        if (packet instanceof ClientboundMoveEntityPacket entityS2CPacket) {
            Entity entity = entityS2CPacket.getEntity(mc.level);
            if (entity == null) {
                return false;
            }

            i = entity.getId();
        } else if (packet instanceof ClientboundEntityPositionSyncPacket) {
            i = ((ClientboundEntityPositionSyncPacket)packet).id();
        } else if (packet instanceof ClientboundTeleportEntityPacket) {
            i = ((ClientboundTeleportEntityPacket)packet).id();
        }

        return i == -1 ? false : attackAura.target == mc.level.getEntity(i);
    }

    private boolean shouldDelay(Packet<?> packet) {
        if (mc.level == null) {
            return false;
        }

        AttackAura attackAura = AttackAura.getInstance();
        Vec3 vec3d = this.getPacketPosition(packet);
        if (vec3d == null) {
            return false;
        }

        if (attackAura.target == null) {
            return false;
        }

        double d = attackAura.getAttackRange();
        double d2 = mc.player.position().distanceTo(vec3d);
        double d3 = mc.player.distanceTo(attackAura.target);
        return d3 > d && d2 < d + 1.5;
    }

    private Vec3 getPacketPosition(Packet<?> packet) {
        if (mc.level == null) {
            return null;
        }

        if (packet instanceof ClientboundTeleportEntityPacket entityPositionS2CPacket) {
            Entity entity = mc.level.getEntity(entityPositionS2CPacket.id());
            if (entity == null) {
                return null;
            }

            PositionMoveRotation entityPosition = entityPositionS2CPacket.change();
            Set set = entityPositionS2CPacket.relatives();
            double d = set.contains(Relative.X) ? entity.getX() + entityPosition.position().x : entityPosition.position().x;
            double d2 = set.contains(Relative.Y) ? entity.getY() + entityPosition.position().y : entityPosition.position().y;
            double d3 = set.contains(Relative.Z) ? entity.getZ() + entityPosition.position().z : entityPosition.position().z;
            return new Vec3(d, d2, d3);
        } else if (packet instanceof ClientboundEntityPositionSyncPacket entityPositionSyncS2CPacket) {
            return entityPositionSyncS2CPacket.position().endPosition();
        } else if (packet instanceof ClientboundMoveEntityPacket entityS2CPacket) {
            Entity entity2 = entityS2CPacket.getEntity(mc.level);
            if (entity2 == null) {
                return null;
            }
            VecDelta delta = entityS2CPacket.getPositionDelta();
            if (delta instanceof VecDelta.Linear linear) {
                return new Vec3(
                    entity2.xOld + linear.xa() / 4096.0,
                    entity2.yOld + linear.ya() / 4096.0,
                    entity2.zOld + linear.za() / 4096.0
                );
            }
            return entity2.position();
        } else {
            return null;
        }
    }

    private void releaseExpired() {
        if (mc.getConnection() != null) {
            float f = this.delayMs.getValue();
            long l = System.currentTimeMillis();
            this.delayedPackets.removeIf(delayedPacket -> {
                if ((float)(l - delayedPacket.time) >= f) {
                    this.applyPacket(delayedPacket.packet);
                    return true;
                } else {
                    return false;
                }
            });
        }
    }

    private void releaseAll() {
        for (BackTrack.DelayedPacket delayedPacket : this.delayedPackets) {
            this.applyPacket(delayedPacket.packet);
        }

        this.delayedPackets.clear();
    }

    private <T extends PacketListener> void applyPacket(Packet<T> packet) {
        if (mc.getConnection() != null) {
            try {
                packet.handle((T)mc.getConnection());
            } catch (Exception exception) {
            }
        }
    }

    private AABB createBox(Entity entity, Vec3 vec3d) {
        if (entity != null && vec3d != null) {
            float f = entity.getBbWidth();
            float f2 = entity.getBbHeight();
            float f3 = f / 2.0F;
            return new AABB(vec3d.x - f3, vec3d.y, vec3d.z - f3, vec3d.x + f3, vec3d.y + f2, vec3d.z + f3);
        } else {
            return null;
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent render3DEvent) {
        PoseStack matrixStack = render3DEvent.getMatrices();
        AttackAura attackAura = AttackAura.getInstance();
        LivingEntity livingEntity = attackAura.target;
        if (livingEntity != null && this.serverPosition != null && mc.player != null) {
            double d = attackAura.getAttackRange();
            double d2 = mc.player.position().distanceTo(this.serverPosition);
            double d3 = mc.player.distanceTo(livingEntity);
            if (d3 > d && d2 < d + 1.5) {
                Vec3 vec3d = mc.gameRenderer.mainCamera().position();
                AABB box = this.createBox(livingEntity, this.serverPosition);

                try (Render3DUtil.BoxBatch boxBatch = Render3DUtil.glowBoxBatch()) {
                    int i = Theme.getAccent();
                    int i2 = ColorUtil.darken(i, 0.076F);
                    int i3 = ColorUtil.darken(i, 0.5F);
                    AABB box2 = box.move(-vec3d.x, -vec3d.y, -vec3d.z);
                    boxBatch.fill(matrixStack, box2, i2);
                    boxBatch.outline(matrixStack, box2, i3);
                    boxBatch.draw();
                }
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent tickEvent) {
        if (mc.level != null && mc.player != null) {
            AttackAura attackAura = AttackAura.getInstance();
            LivingEntity livingEntity = attackAura.target;
            if (livingEntity == null) {
                this.releaseAll();
            } else {
                this.releaseExpired();
            }
        }
    }

    static class DelayedPacket {
        final Packet<?> packet;
        final long time;

        DelayedPacket(Packet<?> packet2) {
            this.packet = packet2;
            this.time = System.currentTimeMillis();
        }
    }
}
