package klodovka.daamky.api.mixin.accessor;

import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Connection.class)
public interface ClientConnectionInvoker {
    @Invoker("doSendPacket")
    void daamky$sendInternal(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flag);
}
