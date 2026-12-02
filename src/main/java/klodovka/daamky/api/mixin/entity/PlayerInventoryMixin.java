package klodovka.daamky.api.mixin.entity;

import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.component.ThrowComponent;

@Mixin(Inventory.class)
public class PlayerInventoryMixin {
    @Inject(method = "setSelectedSlot", at = @At("HEAD"), cancellable = true)
    private void daamky$lockSelectedSlotDuringSwap(int i, CallbackInfo callbackInfo) {
        ThrowComponent throwComponent = ThrowComponent.getInstance();
        if (throwComponent != null && throwComponent.isSwapping()) {
            callbackInfo.cancel();
        }
    }
}
