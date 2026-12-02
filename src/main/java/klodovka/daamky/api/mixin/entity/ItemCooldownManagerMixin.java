package klodovka.daamky.api.mixin.entity;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.server.CooldownItem;
import klodovka.daamky.client.server.HealingPotionCooldown;
import klodovka.daamky.client.server.ServerManager;

@Mixin(ItemCooldowns.class)
public class ItemCooldownManagerMixin {
    @Inject(method = "getCooldownGroup", at = @At("RETURN"), cancellable = true)
    private void daamky$healingPotionGroup(ItemStack itemStack, CallbackInfoReturnable<Identifier> callbackInfoReturnable) {
        if (CooldownItem.HEALING_POTION.matches(itemStack)) {
            if (ServerManager.isFunTime() || ServerManager.isSpookyTime()) {
                callbackInfoReturnable.setReturnValue(HealingPotionCooldown.COOLDOWN_ID);
            }
        }
    }
}
