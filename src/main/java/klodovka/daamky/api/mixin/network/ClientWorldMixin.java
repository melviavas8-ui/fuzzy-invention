package klodovka.daamky.api.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.Daamky;
import klodovka.daamky.client.event.impl.BlockUpdateEvent;
import klodovka.daamky.client.event.impl.EntityRemoveEvent;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.render.EntityStateCache;

@Mixin(ClientLevel.class)
public abstract class ClientWorldMixin {
    @Inject(method = "sendBlockUpdated", at = @At("TAIL"))
    private void daamky$onBlockUpdate(BlockPos blockPos, BlockState blockState, BlockState blockState2, int i, CallbackInfo callbackInfo) {
        if (Daamky.getEventBus().hasListeners(BlockUpdateEvent.class)) {
            BlockUpdateEvent.postUpdate(blockPos, blockState2);
        }
    }

    @WrapOperation(
        method = "sendBlockUpdated",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;blockChanged(Lnet/minecraft/core/BlockPos;I)V"
        )
    )
    private void daamky$skipHiddenBlockRebuild(
        LevelExtractor levelExtractor, BlockPos pos, int flags, Operation<Void> operation, BlockPos blockPos, BlockState blockState, BlockState blockState2, int i
    ) {
        if (!Removals.shouldCullFace(blockState, blockState2)) {
            operation.call(levelExtractor, pos, flags);
        }
    }

    @Inject(method = "setBlocksDirty", at = @At("HEAD"), cancellable = true)
    private void daamky$skipHiddenBlockRerender(BlockPos blockPos, BlockState blockState, BlockState blockState2, CallbackInfo callbackInfo) {
        if (Removals.shouldCullFace(blockState, blockState2)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void daamky$removeBlockBreakParticles(BlockPos blockPos, BlockState blockState, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("block_particles")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "addBreakingParticles", at = @At("HEAD"), cancellable = true)
    private void daamky$removeBlockBreakingParticles(BlockPos blockPos, Direction direction, BlockState blockState, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("block_particles")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "trackExplosionEffects", at = @At("HEAD"), cancellable = true)
    private void daamky$removeExplosionBlockParticles(Vec3 center, float radius, int blockCount, WeightedList<ExplosionParticleInfo> blockParticles, CallbackInfo callbackInfo) {
        if (Removals.isRemoved("explosion_particles")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "doAddParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V", at = @At("HEAD"), cancellable = true)
    private void daamky$removeSculkParticles(
        ParticleOptions particleEffect, boolean flag, boolean flag2, double d, double d2, double d3, double d4, double d5, double d6, CallbackInfo callbackInfo
    ) {
        if (Removals.isParticleRemoved(particleEffect)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "getEntity(I)Lnet/minecraft/world/entity/Entity;", at = @At("RETURN"), cancellable = true)
    private void daamky$previewEntityById(int i, CallbackInfoReturnable<Entity> callbackInfoReturnable) {
        if (callbackInfoReturnable.getReturnValue() == null) {
            Entity entity = EntityStateCache.getEntity(i);
            if (entity != null) {
                callbackInfoReturnable.setReturnValue(entity);
            }
        }
    }

    @Inject(method = "removeEntity", at = @At("HEAD"))
    private void daamky$onEntityRemove(int i, RemovalReason removalReason, CallbackInfo callbackInfo) {
        ClientLevel clientWorld = (ClientLevel)(Object)this;
        Entity entity = clientWorld.getEntity(i);
        if (entity != null) {
            Daamky.getEventBus().post(new EntityRemoveEvent(entity, i, removalReason));
        }
    }
}
