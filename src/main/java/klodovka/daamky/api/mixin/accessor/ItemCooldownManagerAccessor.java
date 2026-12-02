package klodovka.daamky.api.mixin.accessor;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCooldowns.class)
public interface ItemCooldownManagerAccessor {
    @Accessor("cooldowns")
    Map<Identifier, ?> daamky$getEntries();

    @Accessor("tickCount")
    int daamky$getTick();
}
