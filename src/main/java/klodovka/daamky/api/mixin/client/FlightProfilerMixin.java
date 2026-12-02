package klodovka.daamky.api.mixin.client;

import java.util.Optional;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(JvmProfiler.class)
public interface FlightProfilerMixin {
    @Redirect(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/util/Optional;isPresent()Z"))
    private static boolean daamky$disableJfr(Optional<?> optional) {
        return false;
    }
}
