package klodovka.daamky.api.mixin.accessor;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("id")
    int daamky$getAssignedId();

    @Accessor("stuckSpeedMultiplier")
    Vec3 daamky$getMovementMultiplier();

    @Invoker("getInputVector")
    static Vec3 daamky$invokeMovementInputToVelocity(Vec3 vec3d, float f, float f2) {
        throw new AssertionError();
    }
}
