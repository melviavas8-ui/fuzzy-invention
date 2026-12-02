package klodovka.daamky.api.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.AttackEntityEvent;
import klodovka.daamky.client.event.impl.SlotClickEvent;
import klodovka.daamky.client.event.impl.StopUsingItemEvent;
import klodovka.daamky.client.event.impl.UseItemEvent;
import klodovka.daamky.client.feature.impl.combat.AutoCart;
import klodovka.daamky.client.feature.impl.misc.AutoBuild;
import klodovka.daamky.client.feature.impl.misc.ServerAssist;
import klodovka.daamky.client.feature.impl.movement.Spider;
import klodovka.daamky.client.feature.impl.player.ClickAction;
import klodovka.daamky.client.feature.impl.player.FastBreak;
import klodovka.daamky.client.feature.impl.misc.LockSlot;
import klodovka.daamky.client.feature.impl.player.NoInteract;
import klodovka.daamky.client.feature.impl.player.OpenWalls;
import klodovka.daamky.client.util.network.PacketSender;

@Mixin(MultiPlayerGameMode.class)
public abstract class ClientPlayerInteractionManagerMixin {
    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void daamky$fastBreakAttack(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        FastBreak fastBreak = FastBreak.getInstance();
        if (fastBreak != null) {
            if (!blockPos.equals(fastBreak.breakingPos) || direction != fastBreak.breakingDirection) {
                fastBreak.brokeEarly = false;
            }

            fastBreak.breakingPos = blockPos;
            fastBreak.breakingDirection = direction;
        }
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"))
    private void daamky$fastBreakUpdate(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        FastBreak fastBreak = FastBreak.getInstance();
        if (fastBreak != null) {
            if (!blockPos.equals(fastBreak.breakingPos) || direction != fastBreak.breakingDirection) {
                fastBreak.brokeEarly = false;
            }

            fastBreak.breakingPos = blockPos;
            fastBreak.breakingDirection = direction;
        }
    }

    @Inject(method = "stopDestroyBlock", at = @At("HEAD"))
    private void daamky$fastBreakCancel(CallbackInfo callbackInfo) {
        FastBreak fastBreak = FastBreak.getInstance();
        if (fastBreak != null) {
            fastBreak.breakingPos = null;
            fastBreak.breakingDirection = null;
            fastBreak.brokeEarly = false;
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void daamky$noInteract(LocalPlayer clientPlayerEntity, InteractionHand hand, BlockHitResult blockHitResult, CallbackInfoReturnable<InteractionResult> callbackInfoReturnable) {
        AutoCart autoCart = AutoCart.getInstance();
        if (autoCart == null || !autoCart.isPlacing()) {
            AutoBuild autoBuild = AutoBuild.getInstance();
            if (autoBuild == null || !autoBuild.isBuilding()) {
                NoInteract noInteract = NoInteract.getInstance();
                if (noInteract != null && noInteract.shouldBlockBlocks()) {
                    callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
                } else {
                    OpenWalls openWalls = OpenWalls.getInstance();
                    if (openWalls != null && openWalls.hasTarget()) {
                        callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
                    } else {
                        ServerAssist serverAssist = ServerAssist.getInstance();
                        if (serverAssist != null && serverAssist.isUsingItem()) {
                            callbackInfoReturnable.setReturnValue(InteractionResult.FAIL);
                        }
                    }
                }
            }
        }
    }

    @Inject(method = "handlePickItemFromEntity", at = @At("HEAD"), cancellable = true)
    private void daamky$suppressPick(Entity entity, boolean flag, CallbackInfo callbackInfo) {
        ClickAction clickAction = ClickAction.getInstance();
        if (clickAction != null && clickAction.isUsingItem()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void daamky$noInteractEntity(Player playerEntity, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callbackInfoReturnable) {
        NoInteract noInteract = NoInteract.getInstance();
        if (noInteract != null && noInteract.shouldBlockEntities()) {
            callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
    private void daamky$noInteractEntityAtLocation(Player playerEntity, Entity entity, EntityHitResult entityHitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callbackInfoReturnable) {
        NoInteract noInteract = NoInteract.getInstance();
        if (noInteract != null && noInteract.shouldBlockEntities()) {
            callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void daamky$clickSlot(int i, int i2, int i3, ContainerInput slotActionType, Player playerEntity, CallbackInfo callbackInfo) {
        Spider spider = Spider.getInstance();
        if (spider != null && spider.handleSlotClick(i2, i3, slotActionType)) {
            callbackInfo.cancel();
        } else {
            SlotClickEvent slotClickEvent = new SlotClickEvent(i, i2, i3, slotActionType);
            slotClickEvent.post();
            if (slotClickEvent.isCancelled()) {
                callbackInfo.cancel();
            }
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void daamky$usingItemStart(Player playerEntity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callbackInfoReturnable) {
        UseItemEvent useItemEvent = new UseItemEvent(UseItemEvent.Stage.START, hand);
        useItemEvent.post();
        if (useItemEvent.isCancelled()) {
            callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "releaseUsingItem", at = @At("HEAD"), cancellable = true)
    private void daamky$stopUsingItem(Player playerEntity, CallbackInfo callbackInfo) {
        StopUsingItemEvent stopUsingItemEvent = new StopUsingItemEvent(playerEntity.getUseItem());
        stopUsingItemEvent.post();
        if (stopUsingItemEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void daamky$attackEntityPre(Player playerEntity, Entity entity, CallbackInfo callbackInfo, @Share("weaponSlot") LocalIntRef localIntRef) {
        AttackEntityEvent attackEntityEvent = new AttackEntityEvent(playerEntity, entity, AttackEntityEvent.Stage.PRE);
        attackEntityEvent.post();
        localIntRef.set(attackEntityEvent.getWeaponSlot());
        if (attackEntityEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @WrapOperation(
        method = "attack",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private void daamky$attackWithWeapon(
        ClientPacketListener clientPlayNetworkHandler, Packet<?> packet, Operation<Void> operation, Player playerEntity, Entity entity, @Share("weaponSlot") LocalIntRef localIntRef
    ) {
        int i = localIntRef.get();
        int i2 = playerEntity.getInventory().getSelectedSlot();
        if (i >= 0 && i < 9 && i != i2) {
            PacketSender.sendSilent(new ServerboundSetCarriedItemPacket(i));

            try {
                PacketSender.sendSilent(packet);
            } finally {
                PacketSender.sendSilent(new ServerboundSetCarriedItemPacket(i2));
            }
        } else {
            operation.call(clientPlayNetworkHandler, packet);
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void daamky$attackEntityPost(Player playerEntity, Entity entity, CallbackInfo callbackInfo) {
        new AttackEntityEvent(playerEntity, entity, AttackEntityEvent.Stage.POST).post();
    }

    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void daamky$lockSlotDrop(LocalPlayer player, boolean all, CallbackInfo callbackInfo) {
        LockSlot lockSlot = LockSlot.getInstance();
        if (lockSlot != null && lockSlot.isSelectedSlotLocked()) {
            callbackInfo.cancel();
        }
    }
}
