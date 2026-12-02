package klodovka.daamky.api.mixin.accessor;

import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyBindingAccessor {
    @Accessor("key")
    Key daamky$getBoundKey();

    @Accessor("clickCount")
    int daamky$getTimesPressed();

    @Accessor("clickCount")
    void daamky$setTimesPressed(int i);
}
