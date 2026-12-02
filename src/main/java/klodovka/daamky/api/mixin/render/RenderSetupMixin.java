package klodovka.daamky.api.mixin.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import klodovka.daamky.client.feature.impl.render.ambience.Ambience;
import klodovka.daamky.client.render.texture.WhiteLightmap;

@Mixin(RenderSetup.class)
public abstract class RenderSetupMixin {
    @Shadow
    @Final
    RenderPipeline pipeline;

    @ModifyVariable(method = "prepareTextures", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private GpuTextureView daamky$lightmapForDraw(GpuTextureView lightmapTexture) {
        return (!Ambience.isWorldPhase() || this.daamky$isTextLayer()) && Ambience.isLightmapOverridden()
            ? WhiteLightmap.getTextureView()
            : lightmapTexture;
    }

    private boolean daamky$isTextLayer() {
        String string = this.pipeline.getLocation().getPath();
        int i = string.indexOf("text");
        return i >= 0 && (i + 4 == string.length() || string.charAt(i + 4) == '_');
    }
}
