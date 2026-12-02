package klodovka.daamky.api.mixin.render;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import klodovka.daamky.client.event.impl.FogDistanceEvent;
import klodovka.daamky.client.feature.impl.render.Removals;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "getFogType", at = @At("RETURN"), cancellable = true)
    private void daamky$removeLiquidFog(Camera camera, CallbackInfoReturnable<FogType> callbackInfoReturnable) {
        FogType cameraSubmersionType = (FogType)callbackInfoReturnable.getReturnValue();
        boolean flag;
        if (cameraSubmersionType == FogType.LAVA) {
            flag = Removals.isRemoved("lava");
        } else {
            flag = false;
        }

        if (cameraSubmersionType == FogType.WATER && Removals.isRemoved("water")) {
            callbackInfoReturnable.setReturnValue(FogType.ATMOSPHERIC);
        } else if (flag) {
            callbackInfoReturnable.setReturnValue(FogType.ATMOSPHERIC);
        }
    }

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void daamky$fogDistances(Camera camera, int chunks, DeltaTracker tracker, float darken, ClientLevel level,
        CallbackInfoReturnable<net.minecraft.client.renderer.fog.FogData> cir) {
        var fog = cir.getReturnValue();
        if (Removals.isRemoved("fog")) {
            fog.environmentalStart = fog.environmentalEnd = fog.renderDistanceStart = fog.renderDistanceEnd = fog.skyEnd = fog.cloudEnd = Float.MAX_VALUE;
        }
        FogDistanceEvent event = new FogDistanceEvent(level, camera, fog.environmentalStart, fog.renderDistanceStart, fog.environmentalEnd, fog.renderDistanceEnd, fog.skyEnd, fog.cloudEnd);
        event.post();
        fog.environmentalStart = event.getEnvironmentalStart(); fog.environmentalEnd = event.getEnvironmentalEnd();
        fog.renderDistanceStart = event.getRenderDistanceStart(); fog.renderDistanceEnd = event.getRenderDistanceEnd();
        fog.skyEnd = event.getSkyEnd(); fog.cloudEnd = event.getCloudEnd();
    }
}
