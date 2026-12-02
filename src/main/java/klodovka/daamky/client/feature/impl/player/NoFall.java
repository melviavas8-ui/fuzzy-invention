package klodovka.daamky.client.feature.impl.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import klodovka.daamky.api.mixin.accessor.LivingEntityAccessor;
import klodovka.daamky.client.event.EventHandler;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.JumpEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.feature.Category;
import klodovka.daamky.client.feature.Feature;
import klodovka.daamky.client.feature.FeatureInfo;
import klodovka.daamky.client.feature.Subcategory;
import klodovka.daamky.client.util.player.ServerRotationTracker;

@FeatureInfo(
    name = "NoFall",
    description = "feature.impl.player.nofall",
    displayName = "feature.impl.player.nofall",
    category = Category.PLAYER,
    subcategory = Subcategory.PLAYER_TWEAKS
)
public final class NoFall extends Feature {
    private double lastFallDistance;
    private int spoofTicks = -1;
    private int retryCount;
    private boolean receivedTeleport;
    private boolean receivedVelocity;
    private boolean forceJump;
    private int pendingCancels;
    private boolean sentMovePacket;

    @Override
    public void onEnable() {
        this.reset();
        super.onEnable();
    }

    @EventHandler
    public void onWorldChange(GameJoinEvent gameJoinEvent) {
        this.reset();
    }

    @EventHandler
    public void onPlayerTick(PlayerTickEvent playerTickEvent) {
        this.forceJump = false;
        if (this.isSpoofing()) {
            ((LivingEntityAccessor)mc.player).daamky$setJumpingCooldown(0);
            if (this.receivedTeleport && (this.receivedVelocity || ++this.retryCount > 2)) {
                this.forceJump = mc.player.onGround();
                this.resetSpoof();
                this.lastFallDistance = mc.player.fallDistance;
                return;
            }

            if (++this.spoofTicks > 12) {
                this.resetSpoof();
            }
        }

        this.lastFallDistance = mc.player.fallDistance;
    }

    @EventHandler
    public void onInput(MoveInputEvent moveInputEvent) {
        if (this.forceJump) {
            moveInputEvent.setJump(true);
        }
    }

    @EventHandler
    public void onMove(JumpEvent jumpEvent) {
        if (this.isSpoofing()) {
            jumpEvent.cancel();
        }
    }

    @EventHandler
    public void onSendMovement(SendMovementPacketsEvent sendMovementPacketsEvent) {
        if (!sendMovementPacketsEvent.isCancelled()) {
            if (this.isSpoofing()) {
                sendMovementPacketsEvent.cancel();
            } else if (this.shouldSpoofGround(mc.player)) {
                if (this.hasNearbyProjectiles(mc.player)) {
                    sendMovementPacketsEvent.addPackets(this.createGroundPacket(mc.player.getY() + 0.25));
                    this.startSpoof();
                } else {
                    sendMovementPacketsEvent.addPackets(
                        new StatusOnly(true, mc.player.horizontalCollision), ServerboundClientTickEndPacket.INSTANCE, this.createGroundPacket(mc.player.getY())
                    );
                    this.pendingCancels = Math.min(4, this.pendingCancels + 1);
                    this.startSpoof();
                }
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent packetEvent) {
        if (packetEvent.isReceive()) {
            if (packetEvent.getPacket() instanceof ClientboundPlayerPositionPacket) {
                mc.execute(this::handleTeleport);
            } else {
                if (packetEvent.getPacket() instanceof ClientboundSetEntityMotionPacket entityVelocityUpdateS2CPacket) {
                    mc.execute(() -> this.handleVelocity(entityVelocityUpdateS2CPacket.id()));
                }
            }
        } else if (packetEvent.isSend()) {
            if (packetEvent.getPacket() instanceof ServerboundMovePlayerPacket) {
                this.sentMovePacket = true;
            } else {
                if (packetEvent.getPacket() instanceof ServerboundClientTickEndPacket) {
                    if (!this.sentMovePacket && this.pendingCancels > 0) {
                        this.pendingCancels--;
                        packetEvent.cancel();
                    }

                    this.sentMovePacket = false;
                }
            }
        }
    }

    private void handleTeleport() {
        if (this.isSpoofing()) {
            this.receivedTeleport = true;
            this.receivedVelocity = false;
        }
    }

    private void handleVelocity(int i) {
        if (this.receivedTeleport && mc.player != null && i == mc.player.getId()) {
            this.receivedVelocity = true;
        }
    }

    private boolean shouldSpoofGround(LocalPlayer clientPlayerEntity) {
        boolean flag;
        if (clientPlayerEntity.onGround() && !clientPlayerEntity.isPassenger() && !clientPlayerEntity.isFallFlying() && !clientPlayerEntity.isInWater() && !clientPlayerEntity.isInLava() && !clientPlayerEntity.getAbilities().flying) {
            flag = clientPlayerEntity.getAbilities().invulnerable;
        } else {
            flag = true;
        }

        return flag ? false : this.lastFallDistance > clientPlayerEntity.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) && clientPlayerEntity.yo - clientPlayerEntity.getY() > 0.05;
    }

    private boolean hasNearbyProjectiles(LocalPlayer clientPlayerEntity) {
        return !mc.level
            .getEntities(
                clientPlayerEntity,
                clientPlayerEntity.getBoundingBox().inflate(5.5),
                entity2 -> entity2 instanceof AbstractBoat || entity2 instanceof Shulker || entity2 instanceof HappyGhast
            )
            .isEmpty();
    }

    private ServerboundMovePlayerPacket createGroundPacket(double d) {
        float f = mc.player.getYRot();
        float f2 = mc.player.getXRot();
        boolean flag = mc.player.horizontalCollision;
        boolean flag2 = f != ServerRotationTracker.getServerYaw() || f2 != ServerRotationTracker.getServerPitch();
        return flag2
            ? new PosRot(mc.player.getX(), d, mc.player.getZ(), f, f2, true, flag)
            : new Pos(mc.player.getX(), d, mc.player.getZ(), true, flag);
    }

    private boolean isSpoofing() {
        return this.spoofTicks >= 0;
    }

    private void startSpoof() {
        this.resetSpoof();
        this.spoofTicks = 0;
    }

    private void resetSpoof() {
        this.spoofTicks = -1;
        this.retryCount = 0;
        this.receivedTeleport = false;
        this.receivedVelocity = false;
    }

    private void reset() {
        this.resetSpoof();
        this.forceJump = false;
        this.pendingCancels = 0;
    }
}
