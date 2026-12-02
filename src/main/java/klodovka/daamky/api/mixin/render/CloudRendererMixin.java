package klodovka.daamky.api.mixin.render;

import net.minecraft.client.CloudStatus;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.event.impl.CloudRenderEvent;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;
import klodovka.daamky.client.render.shader.AmbienceRenderer;

@Mixin(CloudRenderer.class)
public abstract class CloudRendererMixin {
    @WrapMethod(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V")
    private void daamky$volumetricClouds(int color, CloudStatus cloudStatus, float bottomY, int range, Vec3 cameraPosition, long gameTime, float partialTicks, Operation<Void> original) {
        CloudRenderEvent cloudRenderEvent = new CloudRenderEvent(color, bottomY, 1.0F);
        cloudRenderEvent.post();
        if (cloudRenderEvent.isCancelled()) return;
        Ambience ambience = Ambience.getInstance();
        if (ambience != null && ambience.isVolumetricClouds()) {
            double d = ((double)gameTime + partialTicks) * cloudRenderEvent.getSpeed();
            long l2 = (long)Math.floor(d);
            AmbienceRenderer.INSTANCE.renderClouds(ambience.getActiveProfile(), cloudRenderEvent.getColor(), cloudRenderEvent.getHeight(), cameraPosition, l2, (float)(d - l2));
        } else {
            double time = ((double)gameTime + partialTicks) * cloudRenderEvent.getSpeed();
            long ticks = (long)Math.floor(time);
            original.call(cloudRenderEvent.getColor(), cloudStatus, cloudRenderEvent.getHeight(), range, cameraPosition, ticks, (float)(time - ticks));
        }
    }

    @Inject(method = {"render", "renderOit"}, at = @At("HEAD"), cancellable = true)
    private void daamky$hideReplacedClouds(CallbackInfo ci) {
        Ambience ambience = Ambience.getInstance();
        if (ambience != null && ambience.isEnabled() && ambience.getActiveProfile().atmosphere.isEnabled()
            && (!ambience.getActiveProfile().clouds.isEnabled() || ambience.isVolumetricClouds())) ci.cancel();
    }
}
