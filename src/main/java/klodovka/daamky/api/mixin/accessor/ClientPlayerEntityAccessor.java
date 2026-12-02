package klodovka.daamky.api.mixin.accessor;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LocalPlayer.class)
public interface ClientPlayerEntityAccessor {
    @Accessor("wasSprinting")
    boolean daamky$getLastSprinting();

    @Accessor("wasSprinting")
    void daamky$setLastSprinting(boolean flag);

    @Accessor("lastSentInput")
    void daamky$setLastPlayerInput(Input playerInput);

    @Invoker("sendIsSprintingIfNeeded")
    void daamky$invokeSendSprintingPacket();

    @Invoker("canStartSprinting")
    boolean daamky$invokeCanStartSprinting();

    @Invoker("shouldStopRunSprinting")
    boolean daamky$invokeShouldStopSprinting();
}
