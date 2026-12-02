package klodovka.daamky.api.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import klodovka.daamky.client.render.shader.AmbienceRenderer;

@Mixin(value = LevelRenderer.class, priority = 900)
public class WorldRendererReflectionMixin {
    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void daamky$splitReflectionCapture(LevelRenderer renderer, ChunkSectionsToRender chunks,
        FeatureRenderDispatcher.PreparedFrame features, RenderPass solidPass, Operation<Void> original) {
        if (!AmbienceRenderer.isReflectionsEnabled()) {
            original.call(renderer, chunks, features, solidPass);
            return;
        }
        // Texture copies must run outside passes; the vanilla caller's later
        // close is harmless because FrontendRenderPass.close is idempotent.
        solidPass.close();
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        AmbienceRenderer.INSTANCE.captureOpaque(target);
        try (RenderPass translucentPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "Daamky reflected transparency", target.getColorTextureView(), Optional.empty(),
            target.getDepthTextureView(), OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(translucentPass);
            original.call(renderer, chunks, features, translucentPass);
        }
        AmbienceRenderer.INSTANCE.captureWorldDepth(target);
    }

    @Inject(method = "executeOit", at = @At("HEAD"))
    private void daamky$captureOpaqueOit(CallbackInfo ci) {
        if (AmbienceRenderer.isReflectionsEnabled()) {
            AmbienceRenderer.INSTANCE.captureOpaque(Minecraft.getInstance().gameRenderer.mainRenderTarget());
        }
    }

    @Inject(method = "executeOit", at = @At("RETURN"))
    private void daamky$captureDepthOit(CallbackInfo ci) {
        if (AmbienceRenderer.isReflectionsEnabled()) {
            AmbienceRenderer.INSTANCE.captureWorldDepth(Minecraft.getInstance().gameRenderer.mainRenderTarget());
        }
    }
}
