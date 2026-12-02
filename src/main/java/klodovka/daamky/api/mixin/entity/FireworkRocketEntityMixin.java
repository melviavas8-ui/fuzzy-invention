package klodovka.daamky.api.mixin.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import klodovka.daamky.client.event.impl.FireworkBoostEvent;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void daamky$boost(LivingEntity livingEntity, Vec3 vec3d) {
        if (livingEntity != Minecraft.getInstance().player) {
            livingEntity.setDeltaMovement(vec3d);
        } else {
            FireworkBoostEvent fireworkBoostEvent = new FireworkBoostEvent(livingEntity, 1.5, 1.5);
            fireworkBoostEvent.post();
            if (!fireworkBoostEvent.isModified()) {
                livingEntity.setDeltaMovement(vec3d);
            } else {
                Vec3 vec3d2 = livingEntity.getLookAngle();
                Vec3 vec3d3 = livingEntity.getDeltaMovement();
                double d = fireworkBoostEvent.getHorizontalSpeed();
                double d2 = fireworkBoostEvent.getVerticalSpeed();
                livingEntity.setDeltaMovement(
                    vec3d3.add(
                        vec3d2.x * 0.1 + (vec3d2.x * d - vec3d3.x) * 0.5,
                        vec3d2.y * 0.1 + (vec3d2.y * d2 - vec3d3.y) * 0.5,
                        vec3d2.z * 0.1 + (vec3d2.z * d - vec3d3.z) * 0.5
                    )
                );
            }
        }
    }
}
