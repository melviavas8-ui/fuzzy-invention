package klodovka.daamky.api.mixin.entity;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.api.duck.TumbleHolder;
import klodovka.daamky.client.animation.SnappingSpinAnimation;
import klodovka.daamky.client.feature.impl.render.ItemPhysics;

@Mixin(ItemEntity.class)
public abstract class ItemPhysicsEntityMixin implements TumbleHolder {
    @Unique
    private final SnappingSpinAnimation daamky$tumble = new SnappingSpinAnimation();

    @Override
    public SnappingSpinAnimation daamky$tumble() {
        return this.daamky$tumble;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void daamky$tickTumble(CallbackInfo callbackInfo) {
        ItemEntity itemEntity = (ItemEntity)(Object)this;
        if (itemEntity.level().isClientSide() && ItemPhysics.isActive()) {
            if (!itemEntity.onGround() && !itemEntity.isInWater()) {
                this.daamky$tumble.tick(false, ItemPhysics.getInstance().getSpinSpeed());
            } else {
                this.daamky$tumble.tick(true, ItemPhysics.getInstance().getSpinSpeed());
            }
        }
    }
}
