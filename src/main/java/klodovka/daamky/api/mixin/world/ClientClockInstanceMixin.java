package klodovka.daamky.api.mixin.world;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.event.impl.WorldTimeEvent;

@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public class ClientClockInstanceMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void daamky$visualWorldTime(CallbackInfoReturnable<Long> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) return;
        var defaultClock = mc.level.dimensionType().defaultClock();
        if (defaultClock.isPresent() && mc.level.clockManager().getInstance(defaultClock.get()) == (Object)this) {
            WorldTimeEvent event = new WorldTimeEvent(mc.level, cir.getReturnValueJ());
            event.post();
            cir.setReturnValue(event.getTime());
        }
    }
}
