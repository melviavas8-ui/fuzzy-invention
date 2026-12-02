package klodovka.daamky.api.mixin.network;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.mixin.accessor.ClientConnectionInvoker;
import klodovka.daamky.client.event.impl.PacketEvent;
import klodovka.daamky.client.feature.impl.movement.GuiWalk;
import klodovka.daamky.client.server.donut.CommandTraceComponent;
import klodovka.daamky.client.util.compat.LegacySwingOrderFix;
import klodovka.daamky.client.util.compat.ProtocolUtil;
import klodovka.daamky.client.util.network.TickPacketOrderTracker;
import klodovka.daamky.client.util.player.ServerInputTracker;
import klodovka.daamky.client.util.player.ServerRotationTracker;

@Mixin(Connection.class)
public abstract class ClientConnectionMixin {
    @Unique
    private Input daamky$inputSentThisTick;

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void daamky$onSend(Packet<?> packet, CallbackInfo callbackInfo) {
        PacketEvent packetEvent = new PacketEvent(packet, PacketEvent.Direction.SEND);
        packetEvent.post();
        if (packetEvent.isCancelled()) {
            CommandTraceComponent commandTraceComponent = CommandTraceComponent.getInstance();
            if (commandTraceComponent != null) {
                commandTraceComponent.onPacketCancelled(packet);
            }

            callbackInfo.cancel();
        }
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void daamky$trackServerRotation(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        ServerRotationTracker.onPacketSend(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void daamky$trackTickOrder(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        TickPacketOrderTracker.onPacketSend(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void daamky$trackServerInput(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        ServerInputTracker.onPacketSend(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
    private void daamky$translateForeignClick(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        if (packet instanceof ServerboundContainerClickPacket && ProtocolUtil.sendLegacyClickSlot((ServerboundContainerClickPacket)packet)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void daamky$holdInventorySync(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        if (packet instanceof ServerboundContainerClickPacket) {
            GuiWalk guiWalk = GuiWalk.getInstance();
            if (guiWalk != null) {
                guiWalk.onPacketSent(packet);
            }
        }
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void daamky$traceSent(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        CommandTraceComponent commandTraceComponent = CommandTraceComponent.getInstance();
        if (commandTraceComponent != null) {
            commandTraceComponent.onPacketSent(packet);
        }
    }

    @Inject(method = "doSendPacket", at = @At("HEAD"), cancellable = true)
    private void daamky$dropDuplicateSwing(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        if (packet instanceof ServerboundClientTickEndPacket) {
            this.daamky$inputSentThisTick = null;
        } else if (packet instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
            Input playerInput = playerInputC2SPacket.input();
            if (playerInput.equals(this.daamky$inputSentThisTick)) {
                callbackInfo.cancel();
                return;
            }

            this.daamky$inputSentThisTick = playerInput;
        }

        if (LegacySwingOrderFix.isDuplicateSwing(packet)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "doSendPacket", at = @At("TAIL"))
    private void daamky$swingAfterAttack(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag, CallbackInfo callbackInfo) {
        if (LegacySwingOrderFix.shouldSwingFirst(packet)) {
            ((ClientConnectionInvoker)this).daamky$sendInternal(LegacySwingOrderFix.createSwingPacket(), null, true);
            LegacySwingOrderFix.onSwingSent();
        }
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void daamky$onReceive(ChannelHandlerContext channelHandlerContext, Packet<?> packet, CallbackInfo callbackInfo) {
        ServerRotationTracker.onPacketReceive(packet);
        ServerInputTracker.onPacketReceive(packet);
        PacketEvent packetEvent = new PacketEvent(packet, PacketEvent.Direction.RECEIVE);
        packetEvent.post();
        if (packetEvent.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
