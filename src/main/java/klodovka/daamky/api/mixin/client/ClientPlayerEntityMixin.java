package klodovka.daamky.api.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Iterator;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.api.duck.TicksOnGroundAccessor;
import klodovka.daamky.api.mixin.accessor.ClientPlayerEntityAccessor;
import klodovka.daamky.api.mixin.accessor.InputAccessor;
import klodovka.daamky.client.event.impl.CloseScreenEvent;
import klodovka.daamky.client.event.impl.MoveEvent;
import klodovka.daamky.client.event.impl.MoveInputEvent;
import klodovka.daamky.client.event.impl.PlayerInputPacketEvent;
import klodovka.daamky.client.event.impl.PlayerTickEvent;
import klodovka.daamky.client.event.impl.PostMotionEvent;
import klodovka.daamky.client.event.impl.PostPhysicsEvent;
import klodovka.daamky.client.event.impl.SendMovementPacketsEvent;
import klodovka.daamky.client.event.impl.SlowdownEvent;
import klodovka.daamky.client.event.impl.SprintEvent;
import klodovka.daamky.client.event.impl.TickEvent;
import klodovka.daamky.client.event.impl.UseItemEvent;
import klodovka.daamky.client.feature.component.FreeLookComponent;
import klodovka.daamky.client.feature.component.MovementPauseComponent;
import klodovka.daamky.client.feature.impl.misc.LockSlot;
import klodovka.daamky.client.feature.impl.movement.NoPush;
import klodovka.daamky.client.feature.impl.movement.NoSlow;
import klodovka.daamky.client.feature.impl.movement.Spider;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.network.PacketQueue;
import klodovka.daamky.client.util.player.MovementSimulator;
import klodovka.daamky.client.util.player.ServerInputTracker;
import klodovka.daamky.client.util.player.ServerRotationTracker;
import klodovka.daamky.client.util.player.SprintUtil;

@Mixin(LocalPlayer.class)
public abstract class ClientPlayerEntityMixin implements TicksOnGroundAccessor {
    @Shadow
    public float yBob;
    @Shadow
    public float xBob;
    @Shadow
    public float yBobO;
    @Shadow
    public float xBobO;
    @Shadow
    public ClientInput input;
    @Unique
    private boolean daamky$spoofOnGround;
    @Unique
    private boolean daamky$onGroundValue;
    @Unique
    private int daamky$ticksOnGround;

    @Inject(method = "raycastHitResult(FLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/HitResult;", at = @At("HEAD"))
    private void daamky$crosshairRaytraceHead(float f, Entity entity, CallbackInfoReturnable<HitResult> callbackInfoReturnable) {
        FreeLookComponent.setInCrosshairRaytrace(true);
    }

    @Inject(method = "raycastHitResult(FLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/HitResult;", at = @At("RETURN"))
    private void daamky$crosshairRaytraceTail(float f, Entity entity, CallbackInfoReturnable<HitResult> callbackInfoReturnable) {
        FreeLookComponent.setInCrosshairRaytrace(false);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void daamky$onPlayerSpawn(CallbackInfo callbackInfo) {
        MovementSimulator.resetTicks();
        MovementPauseComponent.clearPause();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void daamky$playerTickFreeze(CallbackInfo callbackInfo) {
        PlayerTickEvent playerTickEvent = new PlayerTickEvent();
        playerTickEvent.post();
        if (playerTickEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void daamky$resyncHeldInput(CallbackInfo callbackInfo) {
        ServerInputTracker.restoreLastInput();
    }

    @WrapWithCondition(
        method = "sendChanges",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private boolean daamky$skipInputWhileHeld(ClientPacketListener clientPlayNetworkHandler, Packet<?> packet) {
        return !(packet instanceof ServerboundPlayerInputPacket) || !ServerInputTracker.isInputSentManually();
    }

    @WrapOperation(method = "rideTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;setInput(ZZZZ)V"))
    private void daamky$steerBoatAsServerSees(AbstractBoat abstractBoatEntity, boolean flag, boolean flag2, boolean flag3, boolean flag4, Operation<Void> operation) {
        if (!ServerInputTracker.isInputSentManually()) {
            operation.call(abstractBoatEntity, flag, flag2, flag3, flag4);
        } else {
            Input playerInput = ServerInputTracker.getLastInput();
            operation.call(abstractBoatEntity, playerInput.left(), playerInput.right(), playerInput.forward(), playerInput.backward());
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/TickThrottler;tick()V", shift = Shift.AFTER))
    private void daamky$onUpdate(CallbackInfo callbackInfo) {
        TickEvent.getInstance().post();
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = Shift.AFTER))
    private void daamky$foreignMoveInput(CallbackInfo callbackInfo) {
        if (!(this.input instanceof KeyboardInput)) {
            Input playerInput2 = this.input.keyPresses;
            float f = daamky$axis(playerInput2.forward(), playerInput2.backward());
            float f2 = daamky$axis(playerInput2.left(), playerInput2.right());
            Vec2 vec2f = new Vec2(f2, f);
            ((InputAccessor)this.input).daamky$setMovementVector(ProtocolUtil.isOlderThan("1.21.5") ? vec2f : vec2f.normalized());
            MoveInputEvent moveInputEvent = new MoveInputEvent(f, f2, playerInput2.jump(), playerInput2.shift(), 0.3);
            moveInputEvent.post();
            if (moveInputEvent.isCancelled()) {
                this.input.keyPresses = new Input(false, false, false, false, false, false, playerInput2.sprint());
                ((InputAccessor)this.input).daamky$setMovementVector(Vec2.ZERO);
            }
        }
    }

    @Unique
    private static float daamky$axis(boolean flag, boolean flag2) {
        if (flag == flag2) {
            return 0.0F;
        } else {
            return flag ? 1.0F : -1.0F;
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;tick()V", shift = Shift.AFTER))
    private void daamky$onPostPhysics(CallbackInfo callbackInfo) {
        new PostPhysicsEvent().post();
    }

    @Inject(
        method = "sendChanges",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;sendPosition()V", shift = Shift.AFTER)
    )
    private void daamky$onPostMotion(CallbackInfo callbackInfo) {
        PostMotionEvent.getInstance().post();
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void daamky$flushPreFlying(CallbackInfo callbackInfo) {
        PacketQueue.flush();
        SendMovementPacketsEvent sendMovementPacketsEvent = new SendMovementPacketsEvent();
        sendMovementPacketsEvent.post();
        LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
        boolean flag = this.daamky$spoofOnGround ? this.daamky$onGroundValue : clientPlayerEntity.onGround();
        if (flag) {
            this.daamky$ticksOnGround++;
        } else {
            this.daamky$ticksOnGround = 0;
        }

        if (sendMovementPacketsEvent.isCancelled()) {
            for (Packet packet : sendMovementPacketsEvent.getPackets()) {
                clientPlayerEntity.connection.send(packet);
            }

            callbackInfo.cancel();
        }
    }

    @Override
    public int daamky$getTicksOnGround() {
        return this.daamky$ticksOnGround;
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vec3 daamky$onMove(Vec3 vec3d) {
        LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
        boolean flag = clientPlayerEntity.onGround();
        MoveEvent moveEvent = new MoveEvent(vec3d.x, vec3d.y, vec3d.z, flag);
        moveEvent.post();
        this.daamky$onGroundValue = moveEvent.isOnGround();
        this.daamky$spoofOnGround = moveEvent.isOnGround() != flag;
        return moveEvent.isCancelled() ? new Vec3(moveEvent.getX(), moveEvent.getY(), moveEvent.getZ()) : vec3d;
    }

    @Redirect(
        method = "sendPosition",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private void daamky$onPlayerInputPacket(ClientPacketListener clientPlayNetworkHandler, Packet<?> packet) {
        if (!(packet instanceof ServerboundPlayerInputPacket playerInputC2SPacket)) {
            clientPlayNetworkHandler.send(packet);
        } else {
            PlayerInputPacketEvent playerInputPacketEvent = new PlayerInputPacketEvent(playerInputC2SPacket.input());
            playerInputPacketEvent.post();
            if (!playerInputPacketEvent.isCancelled()) {
                Input playerInput = playerInputPacketEvent.getInput();
                clientPlayNetworkHandler.send(playerInput.equals(playerInputC2SPacket.input()) ? packet : new ServerboundPlayerInputPacket(playerInput));
            }

            for (Packet packet2 : playerInputPacketEvent.getExtraPackets()) {
                clientPlayNetworkHandler.send(packet2);
            }

            Iterator iterator2 = playerInputPacketEvent.getCallbacks().iterator();

            while (iterator2.hasNext()) {
                ((Runnable)iterator2.next()).run();
            }
        }
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;onGround()Z"))
    private boolean daamky$spoofPacketOnGround(LocalPlayer clientPlayerEntity) {
        return this.daamky$spoofOnGround ? this.daamky$onGroundValue : clientPlayerEntity.onGround();
    }


    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void daamky$onCloseHandledScreen(CallbackInfo callbackInfo) {
        Spider spider = Spider.getInstance();
        if (spider != null) {
            spider.setSelectingItem(false);
        }

        CloseScreenEvent closeScreenEvent = new CloseScreenEvent(Minecraft.getInstance().gui.screen());
        closeScreenEvent.post();
        if (closeScreenEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSprinting()Z", ordinal = 0))
    private void daamky$beforeSprintStopChecks(CallbackInfo callbackInfo) {
        LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
        SprintEvent sprintEvent = new SprintEvent(SprintEvent.Stage.NOSPRINT, false);
        sprintEvent.post();
        if (sprintEvent.isModified()) {
            this.daamky$setSprintState(clientPlayerEntity, sprintEvent.isSprinting());
        }
    }

    @Inject(method = "aiStep", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayfly:Z", ordinal = 0))
    private void daamky$afterSprintStopChecks(CallbackInfo callbackInfo) {
        LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
        SprintEvent sprintEvent = new SprintEvent(SprintEvent.Stage.AFSPRINT, false);
        sprintEvent.post();
        if (sprintEvent.isModified()) {
            this.daamky$setSprintState(clientPlayerEntity, sprintEvent.isSprinting());
        }

        if (clientPlayerEntity.isSprinting() && SprintUtil.shouldStopSprint(clientPlayerEntity)) {
            this.daamky$setSprintState(clientPlayerEntity, false);
        }
    }

    private void daamky$setSprintState(LocalPlayer clientPlayerEntity, boolean flag) {
        clientPlayerEntity.setSprinting(flag);
        ((ClientPlayerEntityAccessor)clientPlayerEntity).daamky$invokeSendSprintingPacket();
    }

    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void daamky$noBlockPush(double d, double d2, CallbackInfo callbackInfo) {
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("blocks")) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "applyInput", at = @At("RETURN"))
    private void daamky$fixArmRotation(CallbackInfo callbackInfo) {
        if (FreeLookComponent.isActive()) {
            float f = FreeLookComponent.getYaw();
            float f2 = FreeLookComponent.getPitch();
            this.xBob = this.xBobO + (f2 - this.xBobO) * 0.5F;
            this.yBob = this.yBobO + (f - this.yBobO) * 0.5F;
        }
    }


    @Inject(method = "isMovingSlowly", at = @At("HEAD"), cancellable = true)
    private void daamky$shouldSlowDownHook(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (NoSlow.getInstance().isEnabled()) {
            LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
            SlowdownEvent slowdownEvent = new SlowdownEvent();
            slowdownEvent.post();
            if (clientPlayerEntity.isVisuallyCrawling() && NoSlow.getInstance().modes.has("crawl") && clientPlayerEntity.isVisuallySwimming() && !clientPlayerEntity.isInWater()) {
                callbackInfoReturnable.setReturnValue(slowdownEvent.isCrawlSlowdown());
            } else {
                if (clientPlayerEntity.isShiftKeyDown() && NoSlow.getInstance().modes.has("sneak")) {
                    callbackInfoReturnable.setReturnValue(slowdownEvent.isSneakSlowdown());
                }
            }
        }
    }

    @Inject(method = "itemUseSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void daamky$activeItemSpeedMultiplier(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        LocalPlayer clientPlayerEntity = (LocalPlayer)(Object)this;
        if (clientPlayerEntity.isUsingItem()) {
            UseItemEvent useItemEvent = new UseItemEvent(UseItemEvent.Stage.ON);
            useItemEvent.post();
            if (useItemEvent.isCancelled()) {
                callbackInfoReturnable.setReturnValue(1.0F);
            }
        }
    }
}
