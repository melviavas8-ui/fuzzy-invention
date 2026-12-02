package klodovka.daamky.api.mixin.network;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.BlockUpdateEvent;
import klodovka.daamky.client.event.impl.GameJoinEvent;
import klodovka.daamky.client.event.impl.ItemPickupEvent;
import klodovka.daamky.client.feature.impl.combat.VelocityControl;
import klodovka.daamky.client.feature.impl.misc.ChatHelper;
import klodovka.daamky.client.feature.impl.render.Particles;

@Mixin(ClientPacketListener.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void daamky$onGameJoin(ClientboundLoginPacket gameJoinS2CPacket, CallbackInfo callbackInfo) {
        Daamky.getEventBus().post(GameJoinEvent.getInstance());
    }

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void daamky$translateChatMessage(String string, CallbackInfo callbackInfo) {
        if (ChatHelper.handleOutgoingMessage(string)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void daamky$onChunkData(ClientboundLevelChunkWithLightPacket chunkDataS2CPacket, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level != null) {
            this.daamky$scanChunk(minecraftClient.level.getChunk(chunkDataS2CPacket.x(), chunkDataS2CPacket.z()), BlockUpdateEvent.Type.LOAD);
        }
    }

    @Inject(method = "handleForgetLevelChunk", at = @At("HEAD"))
    private void daamky$onUnloadChunk(ClientboundForgetLevelChunkPacket unloadChunkS2CPacket, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level != null) {
            this.daamky$scanChunk(minecraftClient.level.getChunk(unloadChunkS2CPacket.pos().x(), unloadChunkS2CPacket.pos().z()), BlockUpdateEvent.Type.UNLOAD);
        }
    }

    @Unique
    private void daamky$scanChunk(LevelChunk worldChunk, BlockUpdateEvent.Type type) {
        if (Daamky.getEventBus().hasListeners(BlockUpdateEvent.class)) {
            int i = worldChunk.getPos().getMinBlockX();
            int i2 = worldChunk.getPos().getMinBlockZ();
            int i3 = worldChunk.getHighestFilledSectionIndex();
            int i4 = worldChunk.getMinY() >> 4;
            boolean flag = type == BlockUpdateEvent.Type.LOAD;
            CompletableFuture.runAsync(() -> {
                BlockState blockState = Blocks.AIR.defaultBlockState();
                BlockUpdateEvent blockUpdateEvent = new BlockUpdateEvent(type);
                MutableBlockPos mutable = new MutableBlockPos();

                for (int i5 = 0; i5 <= i3; i5++) {
                    LevelChunkSection chunkSection = worldChunk.getSection(i5);
                    if (!flag || !chunkSection.hasOnlyAir()) {
                        for (int i6 = 0; i6 < 16; i6++) {
                            int i7 = i5 + i4 << 4 | i6;

                            for (int i8 = 0; i8 < 16; i8++) {
                                for (int i9 = 0; i9 < 16; i9++) {
                                    BlockState blockState2 = flag ? chunkSection.getBlockState(i8, i6, i9) : blockState;
                                    if (!flag || !blockState2.isAir()) {
                                        blockUpdateEvent.fire(mutable.set(i | i8, i7, i2 | i9), blockState2);
                                    }
                                }
                            }
                        }
                    }
                }
            });
        }
    }

    @Inject(method = "handleRespawn", at = @At("TAIL"))
    private void daamky$onPlayerRespawn(ClientboundRespawnPacket playerRespawnS2CPacket, CallbackInfo callbackInfo) {
        Daamky.getEventBus().post(GameJoinEvent.getInstance());
    }

    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void daamky$onItemPickup(ClientboundTakeItemEntityPacket itemPickupAnimationS2CPacket, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level != null) {
            Entity entity = minecraftClient.level.getEntity(itemPickupAnimationS2CPacket.getItemId());
            Entity entity2 = minecraftClient.level.getEntity(itemPickupAnimationS2CPacket.getPlayerId());
            if (entity2 == null) {
                entity2 = minecraftClient.player;
            }

            if (entity != null && entity2 != null) {
                Daamky.getEventBus().post(new ItemPickupEvent(entity2, entity, itemPickupAnimationS2CPacket.getAmount()));
            }
        }
    }

    @Redirect(method = "handleExplosion", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"))
    private void daamky$explosionKnockback(Optional<Vec3> optionalVec3d, Consumer<Vec3> consumer, ClientboundExplodePacket explosionS2CPacket) {
        VelocityControl velocityControl = VelocityControl.getInstance();
        if (velocityControl != null && velocityControl.isEnabled()) {
            boolean flag = explosionS2CPacket.explosionSound().value() == SoundEvents.WIND_CHARGE_BURST.value();
            if (flag) {
                if (velocityControl.cancelWindCharge()) {
                    return;
                }
            } else if (velocityControl.cancelExplosions()) {
                return;
            }
        }

        optionalVec3d.ifPresent(consumer);
    }

    @Redirect(
        method = "handleEntityEvent",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"
        )
    )
    private void daamky$suppressTotemParticles(ParticleEngine particleManager, Entity entity, ParticleOptions particleEffect, int i) {
        Particles particles = Particles.getInstance();
        if (particles == null || !particles.isTotemEnabled()) {
            particleManager.createTrackingEmitter(entity, particleEffect, i);
        }
    }
}
