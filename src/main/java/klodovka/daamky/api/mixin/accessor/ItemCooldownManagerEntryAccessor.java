package klodovka.daamky.api.mixin.accessor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net/minecraft/world/item/ItemCooldowns$CooldownInstance")
public interface ItemCooldownManagerEntryAccessor {
    @Accessor("startTime")
    int daamky$getStartTick();

    @Accessor("endTime")
    int daamky$getEndTick();
}
