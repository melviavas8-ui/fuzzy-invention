package klodovka.daamky.api.mixin.accessor;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("noJumpDelay")
    void daamky$setJumpingCooldown(int i);

    @Accessor("noJumpDelay")
    int daamky$getJumpingCooldown();

    @Accessor("jumping")
    boolean daamky$isJumping();

    @Invoker("getJumpPower")
    float daamky$invokeGetJumpVelocity();

    @Invoker("getEffectiveGravity")
    double daamky$invokeGetEffectiveGravity();
}
