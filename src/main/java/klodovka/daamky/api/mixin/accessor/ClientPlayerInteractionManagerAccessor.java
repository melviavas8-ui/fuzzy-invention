package klodovka.daamky.api.mixin.accessor;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface ClientPlayerInteractionManagerAccessor {
    @Accessor("destroyProgress")
    float daamky$getCurrentBreakingProgress();

    @Accessor("destroyBlockPos")
    BlockPos daamky$getCurrentBreakingPos();

    @Invoker("ensureHasSentCarriedItem")
    void daamky$invokeSyncSelectedSlot();

    @Accessor("carriedIndex")
    int daamky$getLastSelectedSlot();

    @Accessor("carriedIndex")
    void daamky$setLastSelectedSlot(int i);

    @Invoker("startPrediction")
    void invokeSendSequencedPacket(ClientLevel clientWorld, PredictiveAction sequencedPacketCreator);
}
