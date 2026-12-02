package klodovka.daamky.api.mixin.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.feature.impl.movement.NoPush;

@Mixin(FishingHook.class)
public abstract class FishingBobberEntityMixin {
    @Inject(method = "pullEntity", at = @At("HEAD"), cancellable = true)
    private void daamky$noFishingRodPush(Entity entity, CallbackInfo callbackInfo) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("fishing_rod") && entity == minecraftClient.player) {
            callbackInfo.cancel();
        }
    }
}
