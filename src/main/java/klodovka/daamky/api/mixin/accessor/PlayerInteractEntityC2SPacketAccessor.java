package klodovka.daamky.api.mixin.accessor;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerboundInteractPacket.class)
public interface PlayerInteractEntityC2SPacketAccessor {
    @Accessor("entityId")
    int daamky$getEntityId();

    @Mutable
    @Accessor("entityId")
    void daamky$setEntityId(int i);

    @Invoker("createAttackPacket")
    static ServerboundInteractPacket daamky$attack(Entity entity, boolean flag) {
        throw new AssertionError();
    }

    @Invoker("createInteractionPacket")
    static ServerboundInteractPacket daamky$interact(Entity entity, boolean flag, InteractionHand hand) {
        throw new AssertionError();
    }

    @Invoker("createInteractionPacket")
    static ServerboundInteractPacket daamky$interactAt(Entity entity, boolean flag, InteractionHand hand, Vec3 vec3d) {
        throw new AssertionError();
    }
}
