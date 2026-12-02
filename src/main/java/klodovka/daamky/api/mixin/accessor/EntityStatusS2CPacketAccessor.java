package klodovka.daamky.api.mixin.accessor;

import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundEntityEventPacket.class)
public interface EntityStatusS2CPacketAccessor {
    @Accessor("entityId")
    int daamky$getEntityId();
}
