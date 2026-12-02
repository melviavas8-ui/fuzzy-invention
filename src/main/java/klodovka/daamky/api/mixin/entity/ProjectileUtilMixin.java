package klodovka.daamky.api.mixin.entity;

import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.EntityRaycastEvent;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"), cancellable = true)
    private static void daamky$entityTraceRaycast(CallbackInfoReturnable<EntityHitResult> callbackInfoReturnable) {
        EntityHitResult entityHitResult = (EntityHitResult)callbackInfoReturnable.getReturnValue();
        if (entityHitResult != null && entityHitResult.getEntity() != null) {
            EntityRaycastEvent entityRaycastEvent = new EntityRaycastEvent(entityHitResult.getEntity());
            entityRaycastEvent.post();
            if (entityRaycastEvent.isCancelled()) {
                callbackInfoReturnable.setReturnValue(null);
            }
        }
    }

    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"), cancellable = true)
    private static void daamky$entityTraceGetCollision(CallbackInfoReturnable<EntityHitResult> callbackInfoReturnable) {
        EntityHitResult entityHitResult = (EntityHitResult)callbackInfoReturnable.getReturnValue();
        if (entityHitResult != null && entityHitResult.getEntity() != null) {
            EntityRaycastEvent entityRaycastEvent = new EntityRaycastEvent(entityHitResult.getEntity());
            entityRaycastEvent.post();
            if (entityRaycastEvent.isCancelled()) {
                callbackInfoReturnable.setReturnValue(null);
            }
        }
    }
}
