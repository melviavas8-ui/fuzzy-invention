package klodovka.daamky.api.mixin.accessor;

import net.minecraft.world.entity.PositionMoveRotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PositionMoveRotation.class)
public interface PlayerPositionAccessor {
    @Mutable
    @Accessor("yRot")
    void daamky$setYaw(float f);

    @Mutable
    @Accessor("xRot")
    void daamky$setPitch(float f);
}
