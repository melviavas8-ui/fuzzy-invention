package klodovka.daamky.api.mixin.render;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.feature.impl.render.CameraTweaks;
import klodovka.daamky.client.feature.impl.render.AspectRatio;
@Mixin(Camera.class)
public abstract class CameraProjectionMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void daamky$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
        CameraTweaks tweaks = CameraTweaks.getInstance();
        if (tweaks != null) cir.setReturnValue(tweaks.applyZoom(cir.getReturnValueF()));
    }
    @ModifyVariable(method = "setupPerspective", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private float daamky$aspect(float height, float near, float far, float fov, float width, float originalHeight) {
        return width / AspectRatio.getAspectRatio(width / height);
    }
}
