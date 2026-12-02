package klodovka.daamky.api.mixin.world;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.movement.NoPush;

@Mixin(WorldBorder.class)
public abstract class WorldBorderMixin {
    @Inject(method = "isInsideCloseToBorder", at = @At("HEAD"), cancellable = true)
    private void daamky$noWorldBorderCollision(Entity entity, AABB box, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (NoPush.getInstance() != null && NoPush.getInstance().isEnabled() && NoPush.getInstance().pushes.has("world_border") && entity == minecraftClient.player) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}
