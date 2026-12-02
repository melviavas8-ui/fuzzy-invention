package klodovka.daamky.api.mixin.accessor;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionInstance.class)
public interface SimpleOptionAccessor {
    @Accessor("initialValue")
    Object daamky$getDefaultValue();
}
