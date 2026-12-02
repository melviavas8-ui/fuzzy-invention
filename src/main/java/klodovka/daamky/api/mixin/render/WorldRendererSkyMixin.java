package klodovka.daamky.api.mixin.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.event.impl.SkyRenderEvent;
import klodovka.daamky.client.render.CustomSkyRenderer;
import klodovka.daamky.client.render.world.OptifineSkyManager;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererSkyMixin {
    @Shadow
    @Final
    private LevelTargetBundle targets;

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void daamky$customSky(FrameGraphBuilder frameGraphBuilder, CameraRenderState cameraState, GpuBufferSlice gpuBufferSlice, CallbackInfo callbackInfo) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        float f = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        SkyRenderEvent skyRenderEvent = new SkyRenderEvent(frameGraphBuilder, camera, gpuBufferSlice, null, -1, 1.0F, 0.0F, f, 0, 2, 1.0F);
        skyRenderEvent.post();
        if (skyRenderEvent.isCancelled()) {
            boolean flag;
            if (skyRenderEvent.getGradientMode() > 0) {
                flag = true;
            } else {
                flag = false;
                if (skyRenderEvent.getTexture() == null) {
                    return;
                }
            }

            FramePass skyPass = frameGraphBuilder.addPass(ClientInfo.MOD_ID + "-custom-sky");
            this.targets.main = skyPass.readsAndWrites(this.targets.main);
            skyPass.executes(() -> {
                RenderSystem.setShaderFog(gpuBufferSlice);
                if (flag) {
                    CustomSkyRenderer.queueShaderSky(skyRenderEvent.getGradientMode(), skyRenderEvent.getColor(), skyRenderEvent.getAlpha(), skyRenderEvent.getBrightness(), skyRenderEvent.getSegments());
                    CustomSkyRenderer.flushShaderSky();
                }
                if (skyRenderEvent.getTexture() != null) {
                    CustomSkyRenderer.renderTextured(skyRenderEvent.getTexture(), skyRenderEvent.getColor(), skyRenderEvent.getAlpha(), skyRenderEvent.getRotation());
                }
            });

            callbackInfo.cancel();
        }
    }

    @Inject(method = "addSkyPass", at = @At("RETURN"))
    private void daamky$optifineSky(FrameGraphBuilder frameGraphBuilder, CameraRenderState cameraState, GpuBufferSlice gpuBufferSlice, CallbackInfo callbackInfo) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        if (OptifineSkyManager.shouldRender(camera)) {
            FramePass framePass = frameGraphBuilder.addPass(ClientInfo.MOD_ID + "-optifine-sky");
            this.targets.main = framePass.readsAndWrites(this.targets.main);
            framePass.executes(() -> {
                RenderSystem.setShaderFog(gpuBufferSlice);
                OptifineSkyManager.render();
            });
        }
    }
}
