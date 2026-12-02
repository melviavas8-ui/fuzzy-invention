package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.Esp;
import klodovka.daamky.client.feature.impl.render.Removals;
import klodovka.daamky.client.render.EntityStateCache;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderManagerMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void daamky$hideEntityRender(Entity entity, Frustum frustum, double d, double d2, double d3, float f, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (Removals.isEntityHidden(entity)) {
            callbackInfoReturnable.setReturnValue(false);
        } else {
            Esp esp = Esp.getInstance();
            if (esp != null && esp.isChamsTarget(entity)) {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }

    @ModifyReturnValue(method = "distanceToSqr", at = @At("RETURN"))
    private double daamky$previewEntityAtCamera(double d, Entity entity) {
        return EntityStateCache.isCurrent(entity) ? 0.0 : d;
    }
}
