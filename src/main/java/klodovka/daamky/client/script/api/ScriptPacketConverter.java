package klodovka.daamky.client.script.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import klodovka.daamky.api.mixin.accessor.EntityStatusS2CPacketAccessor;
import klodovka.daamky.api.mixin.accessor.PlayerInteractEntityC2SPacketAccessor;
import klodovka.daamky.client.script.ScriptValues;
import tech.sadnes.libs.rhino.NativeObject;

public final class ScriptPacketConverter {
    private ScriptPacketConverter() {
    }

    public static NativeObject toScriptObject(Packet<?> packet) {
        Objects.requireNonNull(packet);
        switch (packet) {
            case ClientboundPlayerPositionPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                PositionMoveRotation change = p.change();
                ScriptValues.putValue(obj, "teleportId", p.id());
                ScriptValues.putValue(obj, "x", change.position().x);
                ScriptValues.putValue(obj, "y", change.position().y);
                ScriptValues.putValue(obj, "z", change.position().z);
                ScriptValues.putValue(obj, "yaw", change.yRot());
                ScriptValues.putValue(obj, "pitch", change.xRot());
                ScriptValues.putValue(obj, "velocity", ScriptConvertUtil.wrapVec(change.deltaMovement()));
                List<String> relative = new ArrayList<>();
                for (Relative flag : p.relatives()) {
                    relative.add(flag.name().toLowerCase(Locale.ROOT));
                }
                ScriptValues.putValue(obj, "relative", ScriptValues.toArray(relative));
                return obj;
            }
            case ClientboundSetEntityMotionPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.id());
                ScriptValues.putValue(obj, "velocity", ScriptConvertUtil.wrapVec(p.movement()));
                return obj;
            }
            case ClientboundExplodePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "x", p.center().x);
                ScriptValues.putValue(obj, "y", p.center().y);
                ScriptValues.putValue(obj, "z", p.center().z);
                p.playerKnockback().ifPresent(knockback -> ScriptValues.putValue(obj, "knockback", ScriptConvertUtil.wrapVec(knockback)));
                return obj;
            }
            case ClientboundSetHealthPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "health", p.getHealth());
                ScriptValues.putValue(obj, "food", p.getFood());
                ScriptValues.putValue(obj, "saturation", p.getSaturation());
                return obj;
            }
            case ClientboundEntityEventPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, ((EntityStatusS2CPacketAccessor) (Object) p).daamky$getEntityId());
                ScriptValues.putValue(obj, "status", (int) p.getEventId());
                return obj;
            }
            case ClientboundUpdateMobEffectPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.getEntityId());
                ScriptValues.putValue(obj, "effect", effectId(p.getEffect()));
                ScriptValues.putValue(obj, "amplifier", p.getEffectAmplifier());
                ScriptValues.putValue(obj, "level", p.getEffectAmplifier() + 1);
                ScriptValues.putValue(obj, "duration", p.getEffectDurationTicks());
                return obj;
            }
            case ClientboundRemoveMobEffectPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "entityId", p.entityId());
                ScriptValues.putValue(obj, "effect", effectId(p.effect()));
                return obj;
            }
            case ClientboundSetHeldSlotPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "slot", p.slot());
                return obj;
            }
            case ClientboundBlockUpdatePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                BlockPos pos = p.getPos();
                ScriptValues.putValue(obj, "x", pos.getX());
                ScriptValues.putValue(obj, "y", pos.getY());
                ScriptValues.putValue(obj, "z", pos.getZ());
                ScriptValues.putValue(obj, "block", BuiltInRegistries.BLOCK.getKey(p.getBlockState().getBlock()).toString());
                return obj;
            }
            case ClientboundSystemChatPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "text", p.content().getString());
                ScriptValues.putValue(obj, "overlay", p.overlay());
                return obj;
            }
            case ClientboundSetActionBarTextPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "text", p.text().getString());
                return obj;
            }
            case ClientboundSetTitleTextPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "text", p.text().getString());
                return obj;
            }
            case ClientboundSetSubtitleTextPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "text", p.text().getString());
                return obj;
            }
            case ClientboundDamageEventPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.entityId());
                ScriptValues.putValue(obj, "source", effectId(p.sourceType()));
                return obj;
            }
            case ClientboundContainerSetSlotPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.getContainerId());
                ScriptValues.putValue(obj, "slot", p.getSlot());
                ScriptValues.putValue(obj, "item", ScriptConvertUtil.wrapStack(p.getItem()));
                return obj;
            }
            case ClientboundContainerSetContentPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.containerId());
                ScriptValues.putValue(obj, "size", p.items().size());
                return obj;
            }
            case ClientboundOpenScreenPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.getContainerId());
                ScriptValues.putValue(obj, "title", p.getTitle().getString());
                return obj;
            }
            case ClientboundContainerClosePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.getContainerId());
                return obj;
            }
            case ClientboundAnimatePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.getId());
                ScriptValues.putValue(obj, "animation", p.getAction());
                return obj;
            }
            case ClientboundSoundPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "sound", effectId(p.getSound()));
                ScriptValues.putValue(obj, "x", p.getX());
                ScriptValues.putValue(obj, "y", p.getY());
                ScriptValues.putValue(obj, "z", p.getZ());
                ScriptValues.putValue(obj, "volume", p.getVolume());
                ScriptValues.putValue(obj, "pitch", p.getPitch());
                return obj;
            }
            case ClientboundAddEntityPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "entityId", p.getId());
                ScriptValues.putValue(obj, "type", BuiltInRegistries.ENTITY_TYPE.getKey(p.getType()).toString());
                ScriptValues.putValue(obj, "x", p.getX());
                ScriptValues.putValue(obj, "y", p.getY());
                ScriptValues.putValue(obj, "z", p.getZ());
                return obj;
            }
            case ClientboundRemoveEntitiesPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "ids", ScriptValues.toArray(p.entityIds()));
                return obj;
            }
            case ClientboundPlayerCombatKillPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "playerId", p.playerId());
                ScriptValues.putValue(obj, "text", p.message().getString());
                return obj;
            }
            case ClientboundPingPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "id", p.getId());
                return obj;
            }
            case ClientboundKeepAlivePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "id", p.getId());
                return obj;
            }
            case ServerboundMovePlayerPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                LocalPlayer player = Minecraft.getInstance().player;
                double currentX = player == null ? 0.0 : player.getX();
                double currentY = player == null ? 0.0 : player.getY();
                double currentZ = player == null ? 0.0 : player.getZ();
                float currentYaw = player == null ? 0.0F : player.getYRot();
                float currentPitch = player == null ? 0.0F : player.getXRot();
                ScriptValues.putValue(obj, "x", p.getX(currentX));
                ScriptValues.putValue(obj, "y", p.getY(currentY));
                ScriptValues.putValue(obj, "z", p.getZ(currentZ));
                ScriptValues.putValue(obj, "yaw", p.getYRot(currentYaw));
                ScriptValues.putValue(obj, "pitch", p.getXRot(currentPitch));
                ScriptValues.putValue(obj, "onGround", p.isOnGround());
                ScriptValues.putValue(obj, "horizontalCollision", p.horizontalCollision());
                ScriptValues.putValue(obj, "changesPosition", p.hasPosition());
                ScriptValues.putValue(obj, "changesLook", p.hasRotation());
                return obj;
            }
            case ServerboundSetCarriedItemPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "slot", p.getSlot());
                return obj;
            }
            case ServerboundUseItemOnPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                BlockHitResult hit = p.hitResult();
                BlockPos pos = hit.getBlockPos();
                ScriptValues.putValue(obj, "x", pos.getX());
                ScriptValues.putValue(obj, "y", pos.getY());
                ScriptValues.putValue(obj, "z", pos.getZ());
                ScriptValues.putValue(obj, "side", hit.getDirection().name().toLowerCase(Locale.ROOT));
                ScriptValues.putValue(obj, "hand", ScriptConvertUtil.handName(p.hand()));
                ScriptValues.putValue(obj, "hit", ScriptConvertUtil.wrapVec(hit.getLocation()));
                ScriptValues.putValue(obj, "sequence", p.sequence());
                return obj;
            }
            case ServerboundUseItemPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "hand", ScriptConvertUtil.handName(p.hand()));
                ScriptValues.putValue(obj, "yaw", p.yRot());
                ScriptValues.putValue(obj, "pitch", p.xRot());
                ScriptValues.putValue(obj, "sequence", p.sequence());
                return obj;
            }
            case ServerboundPlayerActionPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                BlockPos pos = p.getPos();
                ScriptValues.putValue(obj, "action", p.getAction().name().toLowerCase(Locale.ROOT));
                ScriptValues.putValue(obj, "x", pos.getX());
                ScriptValues.putValue(obj, "y", pos.getY());
                ScriptValues.putValue(obj, "z", pos.getZ());
                ScriptValues.putValue(obj, "side", p.getDirection().name().toLowerCase(Locale.ROOT));
                ScriptValues.putValue(obj, "sequence", p.getSequence());
                return obj;
            }
            case ServerboundPunchPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "hand", "main");
                return obj;
            }
            case ServerboundAttackPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.entityId());
                ScriptValues.putValue(obj, "type", "attack");
                return obj;
            }
            case ServerboundInteractPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                putEntity(obj, p.entityId());
                ScriptValues.putValue(obj, "type", p.location().equals(Vec3.ZERO) ? "interact" : "interact_at");
                ScriptValues.putValue(obj, "hand", ScriptConvertUtil.handName(p.hand()));
                return obj;
            }
            case ServerboundContainerClickPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.containerId());
                ScriptValues.putValue(obj, "slot", Integer.valueOf(p.slotNum()));
                ScriptValues.putValue(obj, "button", Integer.valueOf(p.buttonNum()));
                ScriptValues.putValue(obj, "action", p.containerInput().name().toLowerCase(Locale.ROOT));
                return obj;
            }
            case ServerboundPlayerCommandPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "mode", p.getAction().name().toLowerCase(Locale.ROOT));
                return obj;
            }
            case ServerboundChatPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "text", p.message());
                return obj;
            }
            case ServerboundChatCommandPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "command", p.command());
                return obj;
            }
            case ServerboundPlayerInputPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                Input input = p.input();
                ScriptValues.putValue(obj, "forward", input.forward());
                ScriptValues.putValue(obj, "backward", input.backward());
                ScriptValues.putValue(obj, "left", input.left());
                ScriptValues.putValue(obj, "right", input.right());
                ScriptValues.putValue(obj, "jump", input.jump());
                ScriptValues.putValue(obj, "sneak", input.shift());
                ScriptValues.putValue(obj, "sprint", input.sprint());
                return obj;
            }
            case ServerboundContainerClosePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "syncId", p.getContainerId());
                return obj;
            }
            case ServerboundAcceptTeleportationPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "teleportId", p.id());
                return obj;
            }
            case ServerboundPongPacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "id", p.getId());
                return obj;
            }
            case ServerboundKeepAlivePacket p -> {
                NativeObject obj = ScriptValues.newObject();
                ScriptValues.putValue(obj, "id", p.getId());
                return obj;
            }
            default -> {
                return null;
            }
        }
    }

    private static void putEntity(NativeObject nativeObject, int i) {
        ScriptValues.putValue(nativeObject, "entityId", i);
        ClientLevel clientWorld = Minecraft.getInstance().level;
        if (clientWorld != null) {
            Entity entity = clientWorld.getEntity(i);
            if (entity != null) {
                ScriptValues.putValue(nativeObject, "entity", ScriptPlayerApi.wrapEntity(entity));
            }
        }
    }

    private static String effectId(Holder<?> registryEntry) {
        return registryEntry.unwrapKey().map(registryKey -> registryKey.identifier().toString()).orElse("");
    }
}
