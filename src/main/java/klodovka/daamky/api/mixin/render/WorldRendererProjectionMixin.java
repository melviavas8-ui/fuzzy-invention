package klodovka.daamky.api.mixin.render;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.render.ProjectionUtil;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererProjectionMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void daamky$captureMatrices(
        GraphicsResourceAllocator resourceAllocator,
        boolean renderOutline,
        CameraRenderState cameraState,
        GpuBufferSlice terrainFog,
        Vector4f fogColor,
        boolean shouldRenderSky,
        boolean consistentDepthRequired,
        CallbackInfo callbackInfo
    ) {
        ProjectionUtil.updateMatrices(new Matrix4f(cameraState.viewRotationMatrix), new Matrix4f(cameraState.projectionMatrix));
    }
}
